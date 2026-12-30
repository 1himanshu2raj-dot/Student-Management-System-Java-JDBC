package com.jspider.students.repository;

import com.jspider.students.exception.DataAccessException;
import com.jspider.students.exception.ValidationException;
import com.jspider.students.model.Student;
import com.jspider.students.model.StudentDetails;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Persists student records in MySQL using JDBC prepared statements.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.repository.StudentRepository
 */
public final class JdbcStudentRepository implements StudentRepository {
    /** Shared column list for student queries. */
    private static final String SELECT = "SELECT id, rollno, name, email, course, marks FROM students";
    /** Supplies a connection for each repository operation. */
    private final DataSource dataSource;

    /**
     * Creates a repository using the supplied data source.
     *
     * @param dataSource the JDBC data source
     */
    public JdbcStudentRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Adds a student and returns the stored record with its generated ID.
     *
     * @param details the validated student details
     * @return the newly stored student
     */
    @Override
    public Student add(StudentDetails details) {
        String sql = "INSERT INTO students (rollno, name, email, course, marks) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindDetails(statement, details.rollNumber(), details.name(), details.email(),
                    details.course(), details.marks());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Missing generated student ID.");
                }
                return new Student(keys.getLong(1), details);
            }
        } catch (SQLException e) {
            throw writeFailure("add student", e);
        }
    }

    /**
     * Retrieves all students in ascending ID order.
     *
     * @return an unmodifiable snapshot of the students
     */
    @Override
    public List<Student> findAll() {
        String sql = SELECT + " ORDER BY id";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Student> students = new ArrayList<>();
            while (rows.next()) {
                students.add(readStudent(rows));
            }
            return List.copyOf(students);
        } catch (SQLException e) {
            throw new DataAccessException("list students", e);
        }
    }

    /**
     * Looks up a student by the stable database ID.
     *
     * @param id the student database ID
     * @return the matching student, or an empty result
     */
    @Override
    public Optional<Student> findById(long id) {
        return findOne(SELECT + " WHERE id = ?", id);
    }

    /**
     * Looks up a student by roll number.
     *
     * @param rollNumber the student roll number
     * @return the matching student, or an empty result
     */
    @Override
    public Optional<Student> findByRollNumber(int rollNumber) {
        return findOne(SELECT + " WHERE rollno = ?", rollNumber);
    }

    /**
     * Looks up a student by email without regard to case.
     *
     * @param email the email address
     * @return the matching student, or an empty result
     */
    @Override
    public Optional<Student> findByEmail(String email) {
        return findOne(SELECT + " WHERE LOWER(email) = LOWER(?)", email);
    }

    /**
     * Runs a parameterized lookup and maps the first matching row.
     *
     * @param sql the parameterized SQL query
     * @param key the key metadata returned by MySQL
     * @return the matching student, or an empty result
     */
    private Optional<Student> findOne(String sql, Object key) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, key);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readStudent(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("find student", e);
        }
    }

    /**
     * Counts the stored students.
     *
     * @return the number of stored students
     */
    @Override
    public long count() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM students");
             ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getLong(1);
        } catch (SQLException e) {
            throw new DataAccessException("count students", e);
        }
    }

    /**
     * Replaces the fields of the student with the matching ID.
     *
     * @param student the student record
     * @return true if a record was updated
     */
    @Override
    public boolean update(Student student) {
        StudentDetails details = student.detailsForUpdate();
        String sql = "UPDATE students SET rollno = ?, name = ?, email = ?, course = ?, marks = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindDetails(statement, details.rollNumber(), details.name(), details.email(),
                    details.course(), details.marks());
            statement.setLong(6, student.id());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw writeFailure("update student", e);
        }
    }

    /**
     * Deletes the student with the given ID.
     *
     * @param id the student database ID
     * @return true if a record was deleted
     */
    @Override
    public boolean delete(long id) {
        String sql = "DELETE FROM students WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("delete student", e);
        }
    }

    /**
     * Maps duplicate-key errors to validation errors and wraps other SQL failures.
     *
     * @param operation the description of the failed operation
     * @param e the SQL exception
     * @return a validation or data access exception
     */
    private static RuntimeException writeFailure(String operation, SQLException e) {
        // MySQL duplicate key and the SQL standard unique-constraint state used by H2.
        if (e.getErrorCode() == 1062 || "23505".equals(e.getSQLState())) {
            return new ValidationException("That roll number or email already exists.");
        }
        return new DataAccessException(operation, e);
    }

    /**
     * Binds student fields to the first five SQL parameters.
     *
     * @param statement the JDBC statement
     * @param rollNumber the student roll number
     * @param name the person name
     * @param email the email address
     * @param course the course name
     * @param marks the marks on a 0 to 100 scale
     * @throws SQLException if the operation cannot be completed
     */
    private static void bindDetails(PreparedStatement statement, int rollNumber, String name,
                                    String email, String course, double marks) throws SQLException {
        statement.setInt(1, rollNumber);
        statement.setString(2, name);
        statement.setString(3, email);
        statement.setString(4, course);
        statement.setDouble(5, marks);
    }

    /**
     * Maps a result set row to a student.
     *
     * @param row the result set positioned on a student row
     * @return the reconstructed student
     * @throws SQLException if the operation cannot be completed
     */
    private static Student readStudent(ResultSet row) throws SQLException {
        return Student.fromStorage(row.getLong("id"), row.getObject("rollno", Integer.class),
                row.getString("name"), row.getString("email"), row.getString("course"),
                row.getObject("marks", Double.class));
    }
}
