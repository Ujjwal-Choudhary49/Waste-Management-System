# Environmental Waste Management System
HTML/JavaScript frontend, Java backend (records API), Python report script, MySQL.

## Run
1. Install JDK 17+, MySQL, Python 3. Download MySQL Connector/J (jar) into this folder.
2. `mysql -u root -p < schema.sql`
3. `export DB_PASSWORD=yourpassword` (PowerShell: `$env:DB_PASSWORD="yourpassword"`)
4. `javac Server.java`, then `java -cp ".:mysql-connector-j-VERSION.jar" Server` (Windows: `;`)
5. Open http://localhost:8080
6. Report: `pip install mysql-connector-python`, then `python report.py`
