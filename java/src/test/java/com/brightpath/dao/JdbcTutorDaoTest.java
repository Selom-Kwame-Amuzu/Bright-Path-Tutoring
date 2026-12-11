package com.brightpath.dao;

import com.brightpath.model.Tutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JdbcTutorDaoTest {

    private DataSource dataSource;
    private Connection connection;
    private PreparedStatement statement;
    private JdbcTutorDao dao;

    @BeforeEach
    void setUp() throws SQLException {
        dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        dao = new JdbcTutorDao(dataSource);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
    }

    @Test
    void createBindsTutorFieldsAndMapsReturnedTutor() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        String fullName = "Tutor' OR 1 = 1 --";
        String email = "tutor@example.test";

        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true);
        when(resultSet.getInt("tutor_id")).thenReturn(23);
        when(resultSet.getString("full_name")).thenReturn(fullName);
        when(resultSet.getString("email")).thenReturn(email);
        when(resultSet.getBoolean("is_active")).thenReturn(true);

        Tutor created = dao.create(fullName, email);

        assertEquals(new Tutor(23, fullName, email, true), created);
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("VALUES (?, ?)"));
        assertFalse(sql.getValue().contains(fullName));
        assertFalse(sql.getValue().contains(email));
        verify(statement).setString(1, fullName);
        verify(statement).setString(2, email);
        verify(resultSet).close();
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void findByIdReturnsEmptyForInactiveTutor() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);

        Optional<Tutor> found = dao.findById(23);

        assertTrue(found.isEmpty());
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("WHERE tutor_id = ? AND is_active = TRUE"));
        verify(statement).setInt(1, 23);
    }

    @Test
    void findAllUsesActiveTutorsQuery() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);

        List<Tutor> tutors = dao.findAll();

        assertTrue(tutors.isEmpty());
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("WHERE is_active = TRUE"));
    }

    @Test
    void updateBindsValuesAndOnlyUpdatesActiveTutors() throws SQLException {
        when(statement.executeUpdate()).thenReturn(1);
        Tutor tutor = new Tutor(23, "Updated Tutor", "updated@example.test", true);

        assertTrue(dao.update(tutor));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("WHERE tutor_id = ? AND is_active = TRUE"));
        assertTrue(sql.getValue().contains("SET full_name = ?, email = ?"));
        assertFalse(sql.getValue().contains("SET is_active"));
        verify(statement).setString(1, "Updated Tutor");
        verify(statement).setString(2, "updated@example.test");
        verify(statement).setInt(3, 23);
        verify(statement, never()).setBoolean(anyInt(), anyBoolean());
    }

    @Test
    void updateReturnsFalseForInactiveTutorWithoutReactivatingIt() throws SQLException {
        when(statement.executeUpdate()).thenReturn(0);
        Tutor inactiveTutor = new Tutor(23, "Updated Tutor", "updated@example.test", false);

        assertFalse(dao.update(inactiveTutor));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection).prepareStatement(sql.capture());
        assertTrue(sql.getValue().contains("WHERE tutor_id = ? AND is_active = TRUE"));
        assertFalse(sql.getValue().contains("SET is_active"));
        verify(statement, never()).setBoolean(anyInt(), anyBoolean());
    }

    @Test
    void deleteDeactivatesTutorAndRepeatedDeleteReturnsFalse() throws SQLException {
        when(statement.executeUpdate()).thenReturn(1, 0);

        assertTrue(dao.delete(23));
        assertFalse(dao.delete(23));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(connection, times(2)).prepareStatement(sql.capture());
        assertTrue(sql.getAllValues().get(0)
                .contains("UPDATE tutor SET is_active = FALSE WHERE tutor_id = ? AND is_active = TRUE"));
        assertFalse(sql.getAllValues().get(0).contains("DELETE FROM"));
        verify(statement, times(2)).setInt(1, 23);
        verify(statement, times(2)).close();
        verify(connection, times(2)).close();
    }
}
