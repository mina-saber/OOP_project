package com.pos.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Singleton class for MySQL database connection.
 * Provides a single shared connection to the pos_system database.
 */
public class DatabaseConnection {

    // --- Database configuration ---
    private static final String HOST = "127.0.0.1";
    private static final String PORT = "3306";
    private static final String DATABASE = "pos_system";
    private static final String USERNAME = "minaa";
    private static final String PASSWORD = "mina123456#";
    private static final String URL = "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE
            + "?useSSL=false&serverTimezone=Africa/Cairo&allowPublicKeyRetrieval=true";

    /**
     * Returns a new database connection.
     */
    public static Connection getConnection() throws SQLException {
        try {
            // Load MySQL driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USERNAME, PASSWORD);
            
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver not found.", e);
        }
    }

    /**
     * Connection pooling/management should be handled by try-with-resources.
     * This method is kept for backwards compatibility.
     */
    public static void closeConnection() {
        // No-op. Connections are managed individually via try-with-resources.
    }
}
