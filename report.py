"""Summary report: total waste by type and status."""
import os
import mysql.connector

db = mysql.connector.connect(host="localhost", user="root",
                             password=os.environ["DB_PASSWORD"], database="waste")
cur = db.cursor()
cur.execute("SELECT type, status, COUNT(*), SUM(kg) FROM records GROUP BY type, status ORDER BY type")
print(f"{'Type':<10}{'Status':<12}{'Records':>8}{'Kg':>10}")
for kind, status, count, kg in cur.fetchall():
    print(f"{kind:<10}{status:<12}{count:>8}{kg:>10}")
db.close()
