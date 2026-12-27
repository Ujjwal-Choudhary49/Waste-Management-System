import com.sun.net.httpserver.*;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

public class Server {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8080), 0);
        server.createContext("/", x -> send(x, 200, "text/html", Files.readString(Path.of("index.html"))));
        server.createContext("/records", Server::records);
        server.createContext("/collect", Server::collect);
        server.start();
        System.out.println("Open http://localhost:8080");
    }

    static Connection db() throws SQLException {
        return DriverManager.getConnection("jdbc:mysql://localhost:3306/waste", "root", System.getenv("DB_PASSWORD"));
    }

    static void records(HttpExchange x) throws IOException {
        try (Connection c = db()) {
            if (x.getRequestMethod().equals("POST")) {
                Map<String, String> f = form(x);
                try (PreparedStatement st = c.prepareStatement(
                        "INSERT INTO records(location, type, kg, created_on) VALUES (?, ?, ?, CURDATE())")) {
                    st.setString(1, f.get("location"));
                    st.setString(2, f.get("type"));
                    st.setBigDecimal(3, new java.math.BigDecimal(f.get("kg")));
                    st.executeUpdate();
                }
                send(x, 201, "text/plain", "Saved");
                return;
            }
            List<String> rows = new ArrayList<>();
            try (Statement st = c.createStatement(); ResultSet r = st.executeQuery("SELECT * FROM records ORDER BY id DESC")) {
                while (r.next())
                    rows.add("{\"id\":" + r.getInt("id") + ",\"location\":" + quote(r.getString("location"))
                            + ",\"type\":" + quote(r.getString("type")) + ",\"kg\":" + r.getBigDecimal("kg")
                            + ",\"status\":" + quote(r.getString("status")) + "}");
            }
            send(x, 200, "application/json", "[" + String.join(",", rows) + "]");
        } catch (Exception e) {
            e.printStackTrace();
            send(x, 400, "text/plain", "Could not process the request");
        }
    }

    static void collect(HttpExchange x) throws IOException {
        if (!x.getRequestMethod().equals("POST")) { send(x, 405, "text/plain", "Use POST"); return; }
        try (Connection c = db(); PreparedStatement st = c.prepareStatement("UPDATE records SET status = 'Collected' WHERE id = ?")) {
            st.setInt(1, Integer.parseInt(form(x).get("id")));
            st.executeUpdate();
            send(x, 200, "text/plain", "Updated");
        } catch (Exception e) {
            e.printStackTrace();
            send(x, 400, "text/plain", "Could not update");
        }
    }

    static Map<String, String> form(HttpExchange x) throws IOException {
        Map<String, String> map = new HashMap<>();
        for (String pair : new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).split("&")) {
            String[] p = pair.split("=", 2);
            if (p.length == 2) map.put(p[0], URLDecoder.decode(p[1], StandardCharsets.UTF_8));
        }
        return map;
    }

    static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (char ch : s.toCharArray()) {
            if (ch == '"' || ch == '\\') out.append('\\').append(ch);
            else if (ch < 32) out.append(' ');
            else out.append(ch);
        }
        return out.append('"').toString();
    }

    static void send(HttpExchange x, int code, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        x.sendResponseHeaders(code, bytes.length);
        x.getResponseBody().write(bytes);
        x.close();
    }
}
