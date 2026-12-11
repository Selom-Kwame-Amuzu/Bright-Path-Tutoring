package com.brightpath.dao;

import com.brightpath.model.Tutor;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Data-access contract for tutors.
 *
 * <p>Implementations must use parameterized SQL and close every JDBC resource
 * they open.
 */
public interface TutorDao {

    Tutor create(String fullName, String email) throws SQLException;

    Optional<Tutor> findById(int tutorId) throws SQLException;

    List<Tutor> findAll() throws SQLException;

    boolean update(Tutor tutor) throws SQLException;

    boolean delete(int tutorId) throws SQLException;
}
