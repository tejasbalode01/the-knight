package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class DatabaseManager {

    private static final String URL = "jdbc:sqlite:theknight.db";

    public static Connection getConnection() {
        try {
            Connection conn = DriverManager.getConnection(URL);
            createTable(conn);
            return conn;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static void createTable(Connection conn) {
        try (Statement stmt = conn.createStatement()) {

            stmt.execute("PRAGMA journal_mode=WAL;");

            String sql = "CREATE TABLE IF NOT EXISTS users ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "username TEXT UNIQUE,"
                    + "password TEXT,"
                    + "current_health INTEGER DEFAULT 100,"
                    + "rank INTEGER DEFAULT 0,"
                    + "level_index INTEGER DEFAULT 0,"
                    + "last_login TIMESTAMP,"
                    + "play_count INTEGER DEFAULT 0"
                    + ");";

            stmt.execute(sql);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}