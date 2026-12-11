package com.brightpath.dao;

import com.brightpath.model.Student;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Data-access contract for students.
 *
 * <p>Implementations must use parameterized SQL and close every JDBC resource
 * they open.
 */
public interface StudentDao {

    Student create(String fullName) throws SQLException;

    Optional<Student> findById(int studentId) throws SQLException;

    List<Student> findAll() throws SQLException;

    boolean update(Student student) throws SQLException;

    boolean delete(int studentId) throws SQLException;
}
