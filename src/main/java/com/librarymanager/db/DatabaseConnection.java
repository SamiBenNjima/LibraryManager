package com.librarymanager.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Singleton thread-safe (double-checked locking).
 * Une seule connexion SQLite partagée sur toute la durée de vie de l'application.
 */
public class DatabaseConnection {

    private static final String DB_URL = "jdbc:sqlite:resources/library.db";

    private static volatile DatabaseConnection instance;
    private Connection connection;

    private DatabaseConnection() {
        try {
            connection = DriverManager.getConnection(DB_URL);
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to open SQLite connection: " + e.getMessage(), e);
        }
    }

    public static DatabaseConnection getInstance() {
        if (instance == null) {
            synchronized (DatabaseConnection.class) {
                if (instance == null) {
                    instance = new DatabaseConnection();
                }
            }
        }
        return instance;
    }

    public Connection getConnection() {
        return connection;
    }

    /** Utilisé uniquement dans les tests (SQLite in-memory). */
    public static DatabaseConnection getTestInstance(String jdbcUrl) {
        DatabaseConnection tc = new DatabaseConnection(jdbcUrl);
        return tc;
    }

    private DatabaseConnection(String jdbcUrl) {
        try {
            connection = DriverManager.getConnection(jdbcUrl);
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to open test connection: " + e.getMessage(), e);
        }
    }
}
