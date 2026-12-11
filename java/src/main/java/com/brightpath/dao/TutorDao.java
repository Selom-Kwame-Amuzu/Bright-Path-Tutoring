package com.brightpath.dao;

import com.brightpath.model.Tutor;

import java.util.List;
import java.util.Optional;

/**
 * Data-access contract for tutors.
 *
 * <p>Implementations must use parameterized SQL and close every JDBC resource
 * they open.
 */
public interface TutorDao {

    Tutor create(String fullName, String email);

    /**
     * Finds an active tutor by ID.
     */
    Optional<Tutor> findById(int tutorId);

    /**
     * Returns active tutors only.
     */
    List<Tutor> findAll();

    boolean update(Tutor tutor);

    /**
     * Marks a tutor inactive without removing its historical references.
     */
    boolean delete(int tutorId);
}
