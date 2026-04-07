package database;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class UserDAO {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    // ✅ REGISTER WITH DEFAULT VALUES
    public boolean register(String username, String password) {

        String sql = "INSERT INTO users(username, password, current_health, level_index, play_count) VALUES (?, ?, 100, 1, 0)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.executeUpdate();
            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ✅ LOGIN
    public User login(String username, String password) {

        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.setString(2, password);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {

                // ✅ Convert DB (1-based) → Game (0-based)
                int levelIndex = rs.getInt("level_index") - 1;
                if (levelIndex < 0) levelIndex = 0;

                User user = new User(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getInt("current_health"),
                        rs.getInt("power_value"), // kept (not used)
                        levelIndex
                );

                user.setPlayCount(rs.getInt("play_count"));

                String lastLoginStr = rs.getString("last_login");
                if (lastLoginStr != null && !lastLoginStr.isEmpty()) {
                    try {
                        user.setLastLogin(LocalDateTime.parse(lastLoginStr, TIMESTAMP_FORMAT));
                    } catch (Exception ignored) {}
                }

                updateLoginAndPlayCount(user);
                return user;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    // ✅ LOGIN UPDATE
    public static void updateLoginAndPlayCount(User user) {

        String now = LocalDateTime.now().format(TIMESTAMP_FORMAT);

        String sql = "UPDATE users SET last_login = ?, play_count = play_count + 1 WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, now);
            stmt.setInt(2, user.getId());
            stmt.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void saveGameProgress(User user) {

        String sql = "UPDATE users SET current_health=?, level_index=? WHERE id=?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, user.getCurrentHealth());
            stmt.setInt(2, user.getLevel() + 1);   // ✅ already +1 from Game
            stmt.setInt(3, user.getId());

            int rows = stmt.executeUpdate();
            System.out.println("Saved rows: " + rows);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ✅ RANK SYSTEM
    public static int getUserRank(int userId) {

        String sql = """
            SELECT rank FROM (
                SELECT id,
                       DENSE_RANK() OVER (ORDER BY level_index DESC) as rank
                FROM users
            ) WHERE id = ?
        """;

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("rank");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return -1;
    }
}