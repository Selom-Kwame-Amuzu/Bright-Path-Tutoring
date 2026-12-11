package com.brightpath.dao;

import com.brightpath.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JdbcStudentDaoTest {

    private DataSource dataSource;
    private Connection connection;
    private PreparedStatement statement;
    private JdbcStudentDao dao;

    @BeforeEach
    void setUp() throws SQLException {
        dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        dao = new JdbcStudentDao(dataSource);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
    }

    @Test
    void createBindsNameAndMapsReturnedStudent() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        OffsetDateTime createdAt = OffsetDateTime.parse("2025-01-01T10:00:00Z");
        String fullName = "Student' OR 1 = 1 --";

        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true);
        when(resultSet.getInt("student_id")).thenReturn(17);
        when(resultSet.getString("full_name")).thenReturn(fullName);
        when(resultSet.getBoolean("is_active")).thenReturn(true);
        when(resultSet.getObject("created_at", OffsetDateTime.class)).thenReturn(createdAt);

        Student created = dao.create(fullName);

        assertEquals(new Student(17, fullName, true, createdAt), created);
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("VALUES (?)"));
        assertFalse(sql.getValue().contains(fullName));
        verify(statement).setString(1, fullName);
        verify(resultSet).close();
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void createRejectsInvalidNameBeforeAccessingDatabase() throws SQLException {
        for (String fullName : new String[]{null, "", " \t\n", "A".repeat(201), "Name\nHere"}) {
            assertThrows(IllegalArgumentException.class, () -> dao.create(fullName));
        }

        verify(dataSource, never()).getConnection();
    }

    @Test
    void createFailureRetainsSqlExceptionCauseAndClosesResources() throws SQLException {
        SQLException cause = new SQLException("database unavailable");
        when(statement.executeQuery()).thenThrow(cause);

        DataAccessException failure = assertThrows(
                DataAccessException.class,
                () -> dao.create("Valid Student")
        );

        assertEquals("Failed to create student.", failure.getMessage());
        assertEquals(cause, failure.getCause());
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void findByIdReturnsEmptyForInactiveStudent() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);

        Optional<Student> found = dao.findById(17);

        assertTrue(found.isEmpty());
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("WHERE student_id = ? AND is_active = TRUE"));
        verify(statement).setInt(1, 17);
    }

    @Test
    void findByIdFailureIncludesStudentIdAndRetainsCause() throws SQLException {
        SQLException cause = new SQLException("database unavailable");
        when(dataSource.getConnection()).thenThrow(cause);

        DataAccessException failure = assertThrows(
                DataAccessException.class,
                () -> dao.findById(17)
        );

        assertEquals("Failed to find student with ID 17.", failure.getMessage());
        assertEquals(cause, failure.getCause());
    }

    @Test
    void findAllUsesActiveStudentsQuery() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);

        List<Student> students = dao.findAll();

        assertTrue(students.isEmpty());
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("WHERE is_active = TRUE"));
    }

    @Test
    void updateBindsValuesAndOnlyUpdatesActiveStudents() throws SQLException {
        when(statement.executeUpdate()).thenReturn(1);
        Student student = new Student(17, "Updated Student", true, null);

        assertTrue(dao.update(student));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("WHERE student_id = ? AND is_active = TRUE"));
        verify(statement).setString(1, "Updated Student");
        verify(statement).setBoolean(2, true);
        verify(statement).setInt(3, 17);
    }

    @Test
    void updateRejectsInvalidNameBeforeAccessingDatabase() throws SQLException {
        for (String fullName : new String[]{null, "", " \t\n", "A".repeat(201), "Name\nHere"}) {
            Student student = new Student(17, fullName, true, null);
            assertThrows(IllegalArgumentException.class, () -> dao.update(student));
        }

        verify(dataSource, never()).getConnection();
    }

    @Test
    void deleteDeactivatesStudentAndRepeatedDeleteReturnsFalse() throws SQLException {
        when(statement.executeUpdate()).thenReturn(1, 0);

        assertTrue(dao.delete(17));
        assertFalse(dao.delete(17));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection, times(2)).prepareStatement(sql.capture());
        assertTrue(sql.getAllValues().get(0)
                .contains("UPDATE student SET is_active = FALSE WHERE student_id = ? AND is_active = TRUE"));
        assertFalse(sql.getAllValues().get(0).contains("DELETE FROM"));
        verify(statement, times(2)).setInt(1, 17);
        verify(statement, times(2)).close();
        verify(connection, times(2)).close();
    }
}
