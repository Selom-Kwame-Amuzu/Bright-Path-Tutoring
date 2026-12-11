package com.brightpath.dao;

final class TutorSql {

    static final String UPDATE =
            "UPDATE tutor SET full_name = ?, email = ? WHERE tutor_id = ? AND is_active = TRUE";
    static final String DELETE =
            "UPDATE tutor SET is_active = FALSE WHERE tutor_id = ? AND is_active = TRUE";
    private static final String COLUMNS =
            "tutor_id, full_name, email, is_active";
    static final String INSERT =
            "INSERT INTO tutor (full_name, email) VALUES (?, ?) RETURNING " + COLUMNS;
    static final String SELECT_BY_ID =
            "SELECT " + COLUMNS + " FROM tutor WHERE tutor_id = ? AND is_active = TRUE";
    static final String SELECT_ALL =
            "SELECT " + COLUMNS + " FROM tutor WHERE is_active = TRUE ORDER BY tutor_id";

    private TutorSql() {
    }
}
