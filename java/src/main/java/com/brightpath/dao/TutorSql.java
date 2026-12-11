package com.brightpath.dao;

final class TutorSql {

    private static final String COLUMNS =
            "tutor_id, full_name, email, is_active";

    static final String INSERT =
            "INSERT INTO tutor (full_name, email) VALUES (?, ?) RETURNING " + COLUMNS;

    static final String SELECT_BY_ID =
            "SELECT " + COLUMNS + " FROM tutor WHERE tutor_id = ?";

    static final String SELECT_ALL =
            "SELECT " + COLUMNS + " FROM tutor ORDER BY tutor_id";

    static final String UPDATE =
            "UPDATE tutor SET full_name = ?, email = ?, is_active = ? WHERE tutor_id = ?";

    static final String DELETE =
            "DELETE FROM tutor WHERE tutor_id = ?";

    private TutorSql() {
    }
}
