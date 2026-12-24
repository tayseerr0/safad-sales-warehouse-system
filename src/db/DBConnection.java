package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/safad_db";
    private static final String DEFAULT_USER = "safad_app";

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String password = System.getenv("SAFAD_DB_PASSWORD");
        if (password == null || password.isEmpty()) {
            throw new SQLException("Set the SAFAD_DB_PASSWORD environment variable. See README.md.");
        }
        return DriverManager.getConnection(
                setting("SAFAD_DB_URL", DEFAULT_URL),
                setting("SAFAD_DB_USER", DEFAULT_USER),
                password
        );
    }

    public static boolean testConnection() {
        try (Connection connection = getConnection()) {
            return !connection.isClosed();
        } catch (SQLException e) {
            System.out.println("Database connection failed:");
            System.out.println(e.getMessage());
            return false;
        }
    }

    private static String setting(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
