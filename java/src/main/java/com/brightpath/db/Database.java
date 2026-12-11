package com.brightpath.db;

import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Creates JDBC connections through PostgreSQL's {@link PGSimpleDataSource}.
 *
 * <p>Connection settings come from the environment, with defaults that match
 * the README's Docker setup:
 *
 * <pre>
 *   BTP_DB_URL      jdbc:postgresql://localhost:5432/postgres
 *   BTP_DB_USER     postgres
 *   BTP_DB_PASSWORD lab
 * </pre>
 *
 * <p>Use {@link #fromEnvironment()} for the common case, or the constructor
 * when the values are supplied by the caller (for example, a test harness).
 * The returned {@link DataSource} is safe to keep for the life of the
 * application; each {@link #connect()} call obtains a fresh connection.
 */
public final class Database {

    public static final String DEFAULT_URL =
            "jdbc:postgresql://localhost:5432/postgres";
    public static final String DEFAULT_USER = "postgres";
    public static final String DEFAULT_PASSWORD = "lab";

    private final PGSimpleDataSource dataSource;
    private final String url;
    private final String user;

    public Database(String url, String user, String password) {
        PGSimpleDataSource ds = new PGSimpleDataSource();
        ds.setURL(url);
        ds.setUser(user);
        ds.setPassword(password);
        this.dataSource = ds;
        this.url = url;
        this.user = user;
    }

    public static Database fromEnvironment() {
        return new Database(
                env("BTP_DB_URL", DEFAULT_URL),
                env("BTP_DB_USER", DEFAULT_USER),
                env("BTP_DB_PASSWORD", DEFAULT_PASSWORD));
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    /** The configured data source, for callers that need more than {@link #connect()}. */
    public DataSource dataSource() {
        return dataSource;
    }

    public Connection connect() throws SQLException {
        return dataSource.getConnection();
    }

    public String describe() {
        return url + " as " + user;
    }
}
