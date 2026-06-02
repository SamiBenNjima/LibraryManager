package com.librarymanager.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Crée les tables SQLite au premier lancement si elles n'existent pas.
 */
public class DatabaseInitializer {

    private final Connection connection;

    public DatabaseInitializer(Connection connection) {
        this.connection = connection;
    }

    public void initialize() {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS books (
                    id               INTEGER PRIMARY KEY AUTOINCREMENT,
                    title            TEXT NOT NULL,
                    author           TEXT NOT NULL,
                    isbn             TEXT UNIQUE,
                    genre            TEXT,
                    total_copies     INTEGER DEFAULT 1,
                    available_copies INTEGER DEFAULT 1
                )
                """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS members (
                    id            INTEGER PRIMARY KEY AUTOINCREMENT,
                    first_name    TEXT NOT NULL,
                    last_name     TEXT NOT NULL,
                    email         TEXT UNIQUE,
                    status        TEXT DEFAULT 'ACTIVE',
                    registered_at TEXT
                )
                """);

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS borrows (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    book_id     INTEGER NOT NULL REFERENCES books(id),
                    member_id   INTEGER NOT NULL REFERENCES members(id),
                    borrow_date TEXT NOT NULL,
                    due_date    TEXT NOT NULL,
                    return_date TEXT,
                    penalty     REAL DEFAULT 0.0
                )
                """);

        } catch (SQLException e) {
            throw new RuntimeException("Database initialization failed: " + e.getMessage(), e);
        }
    }
}
