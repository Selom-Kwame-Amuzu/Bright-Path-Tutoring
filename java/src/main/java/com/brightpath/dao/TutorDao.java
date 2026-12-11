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

    Optional<Tutor> findById(int tutorId);

    List<Tutor> findAll();

    boolean update(Tutor tutor);

    boolean delete(int tutorId);
}
