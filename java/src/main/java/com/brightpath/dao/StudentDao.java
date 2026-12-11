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

    Optional<Student> findById(int studentId);

    List<Student> findAll();

    boolean update(Student student);

    boolean delete(int studentId);
}
