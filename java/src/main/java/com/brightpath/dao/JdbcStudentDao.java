package com.brightpath.dao;

import com.brightpath.model.Student;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link StudentDao}.
 * Every statement is parameterized, and every JDBC resource
 * is closed with try-with-resources.
 */
public final class JdbcStudentDao implements StudentDao {

    private final DataSource dataSource;

    public JdbcStudentDao(DataSource dataSource) {
        this.dataSource = java.util.Objects.requireNonNull(
                dataSource,
                "dataSource must not be null"
        );
    }

    @Override
    public Student create(String fullName) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(StudentSql.INSERT)) {

            ps.setString(1, fullName);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException("Creating student returned no row.");
                }

                return map(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create student.", e);
        }
    }

    @Override
    public Optional<Student> findById(int studentId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(StudentSql.SELECT_BY_ID)) {

            ps.setInt(1, studentId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find student by ID.", e);
        }
    }

    @Override
    public List<Student> findAll() {
        List<Student> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(StudentSql.SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to retrieve students.", e);
        }

        return result;
    }

    @Override
    public boolean update(Student student) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(StudentSql.UPDATE)) {

            ps.setString(1, student.fullName());
             ps.setBoolean(2, student.active());
             ps.setInt(3, student.studentId());

            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update student.", e);
        }
    }

    @Override
    public boolean delete(int studentId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(StudentSql.DELETE)) {

            ps.setInt(1, studentId);

            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to deactivate student.", e);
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