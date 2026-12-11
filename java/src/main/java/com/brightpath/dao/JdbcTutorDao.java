package com.brightpath.dao;

import com.brightpath.model.Tutor;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * JDBC implementation of {@link TutorDao}. Every statement is parameterized,
 * and every JDBC resource is closed with try-with-resources.
 */
public final class JdbcTutorDao implements TutorDao {

    private final DataSource dataSource;

    public JdbcTutorDao(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(
                dataSource,
                "dataSource must not be null"
        );
    }

    @Override
    public Tutor create(String fullName, String email) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(TutorSql.INSERT)) {

            ps.setString(1, fullName);
            ps.setString(2, email);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException("Creating tutor returned no row.");
                }

                return map(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create tutor.", e);
        }
    }

    @Override
    public Optional<Tutor> findById(int tutorId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(TutorSql.SELECT_BY_ID)) {

            ps.setInt(1, tutorId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find tutor by ID.", e);
        }
    }

    @Override
    public List<Tutor> findAll() {
        List<Tutor> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(TutorSql.SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                result.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to retrieve tutors.", e);
        }

        return result;
    }

    @Override
    public boolean update(Tutor tutor) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(TutorSql.UPDATE)) {

            ps.setString(1, tutor.fullName());
            ps.setString(2, tutor.email());
            ps.setBoolean(3, tutor.active());
            ps.setInt(4, tutor.tutorId());

            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update tutor.", e);
        }
    }

    @Override
    public boolean delete(int tutorId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(TutorSql.DELETE)) {

            ps.setInt(1, tutorId);

            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to deactivate tutor.", e);
        }
    }

    private static Tutor map(ResultSet rs) throws SQLException {
        return new Tutor(
                rs.getInt("tutor_id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getBoolean("is_active")
        );
    }
}