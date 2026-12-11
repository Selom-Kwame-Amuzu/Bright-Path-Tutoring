package com.brightpath.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Creates JDBC connections from environment variables, with defaults that match
 * the README's Docker setup.
 *
 * <pre>
 *   BTP_DB_URL      jdbc:postgresql://localhost:5432/postgres
 *   BTP_DB_USER     postgres
 *   BTP_DB_PASSWORD lab
 * </pre>
 */
public final class Database {

    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Database fromEnvironment() {
        String url = env("BTP_DB_URL", "jdbc:postgresql://localhost:5432/postgres");
        String user = env("BTP_DB_USER", "postgres");
        String password = env("BTP_DB_PASSWORD", "lab");
        return new Database(url, user, password);
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public String describe() {
        return url + " as " + user;
    }
}
