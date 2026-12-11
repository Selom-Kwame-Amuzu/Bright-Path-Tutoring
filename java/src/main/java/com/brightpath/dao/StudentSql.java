package com.brightpath.dao;

final class StudentSql {

    private static final String COLUMNS =
            "student_id, full_name, is_active, created_at";

    static final String INSERT =
            "INSERT INTO student (full_name) VALUES (?) RETURNING " + COLUMNS;

    static final String SELECT_BY_ID =
            "SELECT " + COLUMNS + " FROM student WHERE student_id = ? AND is_active = TRUE";

    static final String SELECT_ALL =
            "SELECT " + COLUMNS + " FROM student WHERE is_active = TRUE ORDER BY student_id";

    static final String UPDATE =
            "UPDATE student SET full_name = ?, is_active = ? WHERE student_id = ? AND is_active = TRUE";

    static final String DELETE =
            "UPDATE student SET is_active = FALSE WHERE student_id = ? AND is_active = TRUE";

    private StudentSql() {
    }
}
