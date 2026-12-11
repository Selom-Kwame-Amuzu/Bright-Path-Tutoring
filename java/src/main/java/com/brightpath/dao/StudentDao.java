package com.brightpath.dao;

import com.brightpath.model.Student;

import java.util.List;
import java.util.Optional;

/**
 * Data-access contract for students.
 *
 * <p>Implementations must use parameterized SQL and close every JDBC resource
 * they open.
 */
public interface StudentDao {

    Student create(String fullName);

    /**
     * Finds an active student by ID.
     */
    Optional<Student> findById(int studentId);

    /**
     * Returns active students only.
     */
    List<Student> findAll();

    boolean update(Student student);

    /**
     * Marks a student inactive without removing its historical references.
     */
    boolean delete(int studentId);
}
