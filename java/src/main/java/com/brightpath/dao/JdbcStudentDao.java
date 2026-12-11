package com.brightpath.dao;

import com.brightpath.db.Database;
import com.brightpath.model.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link StudentDao}. Every statement is parameterized,
 * and every JDBC resource is closed with try-with-resources.
 */
public final class JdbcStudentDao implements StudentDao {

    private static final String COLUMNS =
            "student_id, full_name, is_active, created_at";

    private static final String INSERT =
            "INSERT INTO student (full_name) VALUES (?) RETURNING " + COLUMNS;

    private static final String SELECT_BY_ID =
            "SELECT " + COLUMNS + " FROM student WHERE student_id = ?";

    private static final String SELECT_ALL =
            "SELECT " + COLUMNS + " FROM student ORDER BY student_id";

    private static final String UPDATE =
            "UPDATE student SET full_name = ?, is_active = ? WHERE student_id = ?";

    private static final String DELETE =
            "DELETE FROM student WHERE student_id = ?";

    private final Database database;

    public JdbcStudentDao(Database database) {
        this.database = database;
    }

    @Override
    public Student create(String fullName) throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, fullName);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return map(rs);
            }
        }
    }

    @Override
    public Optional<Student> findById(int studentId) throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Student> findAll() throws SQLException {
        List<Student> result = new ArrayList<>();
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    @Override
    public boolean update(Student student) throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, student.fullName());
            ps.setBoolean(2, student.active());
            ps.setInt(3, student.studentId());
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public boolean delete(int studentId) throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setInt(1, studentId);
            return ps.executeUpdate() == 1;
        }
    }

    private static Student map(ResultSet rs) throws SQLException {
        return new Student(
                rs.getInt("student_id"),
                rs.getString("full_name"),
                rs.getBoolean("is_active"),
                rs.getObject("created_at", java.time.OffsetDateTime.class)
        );
    }
}
