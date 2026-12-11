package com.brightpath;

import com.brightpath.dao.DataAccessException;
import com.brightpath.dao.JdbcStudentDao;
import com.brightpath.dao.JdbcTutorDao;
import com.brightpath.dao.StudentDao;
import com.brightpath.dao.TutorDao;
import com.brightpath.db.DatabaseDataSource;
import com.brightpath.model.Student;
import com.brightpath.model.Tutor;
import com.brightpath.ui.Table;

import javax.sql.DataSource;
import java.util.List;

public final class App {

    private App() {
    }

    public static void main(String[] args) {
        DatabaseDataSource databaseDataSource = new DatabaseDataSource();
        DataSource dataSource = databaseDataSource.getDataSource();

        System.out.println("Connecting with PostgreSQL DataSource");

        StudentDao students = new JdbcStudentDao(dataSource);
        TutorDao tutors = new JdbcTutorDao(dataSource);

        try {
            demoStudents(students);
            demoTutors(tutors);
            System.out.println("Demo completed successfully.");
        } catch (DataAccessException e) {
            System.err.println("Demo failed: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static void demoStudents(StudentDao dao) {
        System.out.println();
        System.out.println("=== STUDENT CRUD ===");
        printStudents("Before create", dao.findAll());

        Student created = dao.create("Demo Student");
        System.out.println("Created: " + created);

        Student found = dao.findById(created.studentId())
                .orElseThrow(() -> new IllegalStateException("created student not found"));
        System.out.println("Read back: " + found);

        Student changed = new Student(
                found.studentId(),
                "Demo Student (updated)",
                found.active(),
                found.createdAt()
        );

        boolean updated = dao.update(changed);
        System.out.println("Updated: " + updated + " -> " + dao.findById(changed.studentId()));

        boolean deleted = dao.delete(created.studentId());
        System.out.println("Deleted: " + deleted
                + " (present after delete: "
                + dao.findById(created.studentId()).isPresent() + ")");

        printStudents("After delete", dao.findAll());
    }

    private static void demoTutors(TutorDao dao) {
        System.out.println();
        System.out.println("=== TUTOR CRUD ===");
        printTutors("Before create", dao.findAll());

        String email = "demo.tutor." + System.currentTimeMillis() + "@brightpath.test";

        Tutor created = dao.create("Demo Tutor", email);
        System.out.println("Created: " + created);

        Tutor found = dao.findById(created.tutorId())
                .orElseThrow(() -> new IllegalStateException("created tutor not found"));
        System.out.println("Read back: " + found);

        Tutor changed = new Tutor(
                found.tutorId(),
                "Demo Tutor (updated)",
                found.email(),
                found.active()
        );

        boolean updated = dao.update(changed);
        System.out.println("Updated: " + updated + " -> " + dao.findById(changed.tutorId()));

        boolean deleted = dao.delete(created.tutorId());
        System.out.println("Deleted: " + deleted
                + " (present after delete: "
                + dao.findById(created.tutorId()).isPresent() + ")");

        printTutors("After delete", dao.findAll());
    }

    private static void printStudents(String title, List<Student> students) {
        List<String[]> rows = students.stream()
                .map(s -> new String[]{
                        Integer.toString(s.studentId()),
                        s.fullName(),
                        Boolean.toString(s.active()),
                        s.createdAt() == null ? "" : s.createdAt().toString()
                })
                .toList();

        Table.print(title,
                List.of("student_id", "full_name", "is_active", "created_at"),
                rows);
    }

    private static void printTutors(String title, List<Tutor> tutors) {
        List<String[]> rows = tutors.stream()
                .map(t -> new String[]{
                        Integer.toString(t.tutorId()),
                        t.fullName(),
                        t.email() == null ? "" : t.email(),
                        Boolean.toString(t.active())
                })
                .toList();

        Table.print(title,
                List.of("tutor_id", "full_name", "email", "is_active"),
                rows);
    }
}