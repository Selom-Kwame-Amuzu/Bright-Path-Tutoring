package com.brightpath.db;

import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;

public final class DatabaseDataSource {

    private final PGSimpleDataSource dataSource;

    public DatabaseDataSource() {
        this.dataSource = createDataSource();
    }

    private PGSimpleDataSource createDataSource() {
        PGSimpleDataSource ds = new PGSimpleDataSource();

        ds.setURL(requiredEnv("DB_URL"));
        ds.setUser(requiredEnv("DB_USER"));
        ds.setPassword(requiredEnv("DB_PASSWORD"));

        return ds;
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required environment variable is missing: " + name
            );
        }

        return value;
    }

    public DataSource getDataSource() {
        return dataSource;
    }
}