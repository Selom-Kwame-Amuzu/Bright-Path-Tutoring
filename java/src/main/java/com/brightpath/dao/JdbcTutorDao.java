package com.brightpath.dao;

import com.brightpath.db.Database;
import com.brightpath.model.Tutor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link TutorDao}. Every statement is parameterized,
 * and every JDBC resource is closed with try-with-resources.
 */
public final class JdbcTutorDao implements TutorDao {

    private static final String COLUMNS =
            "tutor_id, full_name, email, is_active";

    private static final String INSERT =
            "INSERT INTO tutor (full_name, email) VALUES (?, ?) RETURNING " + COLUMNS;

    private static final String SELECT_BY_ID =
            "SELECT " + COLUMNS + " FROM tutor WHERE tutor_id = ?";

    private static final String SELECT_ALL =
            "SELECT " + COLUMNS + " FROM tutor ORDER BY tutor_id";

    private static final String UPDATE =
            "UPDATE tutor SET full_name = ?, email = ?, is_active = ? WHERE tutor_id = ?";

    private static final String DELETE =
            "DELETE FROM tutor WHERE tutor_id = ?";

    private final Database database;

    public JdbcTutorDao(Database database) {
        this.database = database;
    }

    @Override
    public Tutor create(String fullName, String email) throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return map(rs);
            }
        }
    }

    @Override
    public Optional<Tutor> findById(int tutorId) throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, tutorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Tutor> findAll() throws SQLException {
        List<Tutor> result = new ArrayList<>();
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
    public boolean update(Tutor tutor) throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, tutor.fullName());
            ps.setString(2, tutor.email());
            ps.setBoolean(3, tutor.active());
            ps.setInt(4, tutor.tutorId());
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public boolean delete(int tutorId) throws SQLException {
        try (Connection conn = database.connect();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setInt(1, tutorId);
            return ps.executeUpdate() == 1;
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
