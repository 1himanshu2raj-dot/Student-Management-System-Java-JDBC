package com.jspider.students;

import com.jspider.students.console.StudentConsole;
import com.jspider.students.exception.DataAccessException;
import com.jspider.students.exception.ValidationException;
import com.jspider.students.model.Student;
import com.jspider.students.model.StudentDetails;
import com.jspider.students.repository.JdbcStudentRepository;
import com.jspider.students.repository.StudentRepository;
import com.jspider.students.service.StudentService;
import org.h2.jdbcx.JdbcDataSource;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests JDBC operations and console flows using an isolated H2 database.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.repository.JdbcStudentRepository
 */
class StudentManagementTest {
    /** Keeps the isolated H2 database open during a test. */
    private Connection connection;
    /** JDBC storage under test. */
    private StudentRepository repository;
    /** Service using the test repository. */
    private StudentService service;

    /** Creates a JUnit test instance. */
    StudentManagementTest() {
    }

    /**
     * Checks that incomplete legacy records cannot overwrite a complete row.
     */
    @Test
    void incompleteRecordCannotBeSaved() {
        Student saved = service.add(new StudentDetails(7, "Ana", "ana@example.com", "Art", 90));
        Student incomplete = Student.fromStorage(saved.id(), null, "Ana", "ana@example.com", "Art", null);
        assertThrows(ValidationException.class, () -> repository.update(incomplete));
        assertEquals(saved, service.findById(saved.id()));
    }

    /**
     * Creates an isolated H2 database and loads the project schema before each test.
     *
     * @throws Exception if the operation cannot be completed
     */
    @BeforeEach
    void setUp() throws Exception {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL";
        // Keep this database alive across the repository's short-lived connections.
        connection = DriverManager.getConnection(url);
        try (Reader schema = Files.newBufferedReader(Path.of("schema.sql"))) {
            RunScript.execute(connection, schema);
        }
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL(url + ";SCHEMA=student_management");
        repository = new JdbcStudentRepository(dataSource);
        service = new StudentService(repository);
    }

    /**
     * Closes the connection that keeps the test database alive.
     *
     * @throws SQLException if the operation cannot be completed
     */
    @AfterEach
    void tearDown() throws SQLException {
        connection.close();
    }

    /**
     * Verifies that editing or deleting one of two same-name students leaves the other unchanged.
     */
    @Test
    void updateAndDeleteOnlyAffectTheSelectedIdForDuplicateNames() {
        Student first = service.add(new StudentDetails(21, "Asha Roy", "asha1@example.com", "Physics", 61));
        Student second = service.add(new StudentDetails(22, "Asha Roy", "asha2@example.com", "Math", 83));
        assertNotEquals(first.id(), second.id());
        var edited = new StudentDetails(23, "Asha Roy", "asha2@example.com", "Economics", 95.75);
        service.update(second.id(), edited);
        assertEquals(List.of(first, new Student(second.id(), edited)), service.list());
        assertTrue(repository.findByRollNumber(22).isEmpty());
        assertEquals(second.id(), service.findByRollNumber(23).id());
        service.delete(second.id());
        assertTrue(repository.findById(second.id()).isEmpty());
        assertEquals(List.of(first), service.list());
    }

    /**
     * Verifies that updates and deletes for missing IDs do not change stored rows.
     */
    @Test
    void unknownIdLeavesExistingRecordsUntouched() {
        Student student = service.add(new StudentDetails(5, "Ben", "ben@example.com", "Math", 100));
        Student missing = new Student(50, new StudentDetails(6, "Chris", "chris@example.com", "Chemistry", 0));
        assertFalse(repository.update(missing));
        assertFalse(repository.delete(missing.id()));
        assertEquals(List.of(student), repository.findAll());
    }

    /**
     * Checks that apostrophes and SQL-like lookup input are handled as data.
     */
    @Test
    void quotesAreStoredAndSqlTextInAQueryIsTreatedLiterally() {
        var details = new StudentDetails(3, "Sam O'Neill", "sam@example.com", "C++", 98);
        Student saved = service.add(details);
        assertEquals(saved, service.findById(saved.id()));
        assertTrue(repository.findByEmail("' OR 1 = 1 -- ").isEmpty());
        assertEquals(1, service.count());
    }

    /**
     * Checks unique constraints on inserts and updates without console validation.
     */
    @Test
    void databaseRejectsDuplicateRollAndEmailEvenOutsideConsole() {
        Student first = service.add(new StudentDetails(33, "Amy", "amy@example.com", "Math", 80));
        Student second = service.add(new StudentDetails(42, "Amy", "amy2@example.com", "Math", 81));
        var sameRoll = new StudentDetails(33, "Ana", "ana@example.com", "Math", 92);
        var sameEmail = new StudentDetails(44, "Ana", "AMY@example.com", "Math", 92);
        assertThrows(ValidationException.class, () -> service.add(sameRoll));
        assertThrows(ValidationException.class, () -> service.add(sameEmail));
        assertThrows(ValidationException.class, () -> service.update(second.id(), sameRoll));
        assertThrows(ValidationException.class, () -> service.update(second.id(), sameEmail));
        assertEquals(List.of(first, second), service.list());
    }

    /**
     * Exercises input retries and preservation of unchanged fields.
     */
    @Test
    void consoleRetriesInvalidInputAndKeepsBlankEdits() {
        String output = runConsole("2", "1", "-1", "15", " ", "Jia3", "  Jia  ", "bad", "jia@example.com",
                "@@", "Arts", "abc", "NaN", "101", "85.5", "4", "oops", "0", "1", "6",
                "", "", "", "Biology", "", "3", "1", "0");
        assertTrue(output.contains("No student records yet."));
        assertTrue(output.contains("Added student with ID 1."));
        assertTrue(output.contains("85.50"));
        var expected = new StudentDetails(15, "Jia", "jia@example.com", "Biology", 85.5);
        assertEquals(List.of(new Student(1, expected)), service.list());
    }

    /**
     * Checks that deletion requires confirmation.
     */
    @Test
    void consoleRequiresConfirmationToDelete() {
        Student saved = service.add(new StudentDetails(22, "Leo", "leo@example.com", "English", 84));
        String output = runConsole("5", Long.toString(saved.id()), "", "0");
        assertTrue(output.contains("leo@example.com"));
        assertTrue(output.contains("Deletion cancelled."));
        assertTrue(repository.findById(saved.id()).isPresent());
        runConsole("5", Long.toString(saved.id()), "YES", "0");
        assertTrue(service.list().isEmpty());
    }

    /**
     * Checks that the first menu choice works with a leading byte order mark.
     */
    @Test
    void redirectedInputCanStartWithAByteOrderMark() {
        runConsole("\uFEFF1", "19", "Sara", "sara@example.com", "Music", "39", "0");
        assertEquals("Sara", service.findByRollNumber(19).name());
    }

    /**
     * Checks that incomplete input is not persisted.
     */
    @Test
    void interruptedEntryDoesNotSaveAnIncompleteRecord() {
        runConsole("1", "9", "Maya", "maya@example.com", "Biology");
        assertTrue(service.list().isEmpty());
    }

    /**
     * Checks bulk entry, duplicate prompts and the student count.
     */
    @Test
    void multipleEntryRetriesDuplicatesAndReportsBothIds() {
        String output = runConsole("8", "bad", "-1", "2",
                "1", "Rita", "rita1@example.com", "Math", "0",
                "1", "2", "Rita", "RITA1@example.com", "rita2@example.com", "MATH", "100",
                "6", "IT", "7", "11", "0");
        assertTrue(output.contains("Student 2 of 2"));
        assertTrue(output.contains("Roll number already exists"));
        assertTrue(output.contains("Email already exists"));
        assertTrue(output.contains("rita1@example.com"));
        assertTrue(output.contains("rita2@example.com"));
        assertTrue(output.contains("[1, 2]"));
        assertTrue(output.contains("Total students: 2"));
        assertEquals(2, service.count());
    }

    /**
     * Checks that roll-number selection uses the correct student when IDs overlap.
     */
    @Test
    void rollAndIdSelectDifferentStudentsEvenWhenNumbersOverlap() {
        Student first = service.add(new StudentDetails(2, "Lee", "lee1@example.org", "Arts", 59));
        Student second = service.add(new StudentDetails(1, "Lee", "lee2@example.org", "IT", 61));
        assertTrue(runConsole("9", "1", "0").contains("lee2@example.org"));
        assertTrue(runConsole("10", "LEE1@example.org", "0").contains("lee1@example.org"));
        runConsole("4", "R1", "4", "98.75", "0");
        assertEquals(98.75, service.findById(second.id()).marks());
        assertEquals(first, service.findById(1));
        runConsole("5", "r1", "y", "0");
        assertEquals(List.of(first), service.list());
    }

    /**
     * Checks conflicting edits, field updates and cancellation.
     */
    @Test
    void singleFieldEditRetriesConflictsAndSupportsCancellation() {
        service.add(new StudentDetails(70, "Ana", "ana@example.com", "IT", 92));
        service.add(new StudentDetails(71, "Ana", "ana2@example.com", "CS", 84));
        String output = runConsole("4", "2", "2", "ana@example.com", "new@example.com",
                "4", "2", "7", "70", "80", "4", "2", "0", "5", "0");
        assertTrue(output.contains("Update cancelled."));
        assertEquals(2, service.findByEmail("new@example.com").id());
        assertEquals(2, service.findByRollNumber(80).id());
        assertEquals(84.0, service.findById(2).marks());
    }

    /**
     * Checks that bulk entry keeps completed records when input ends.
     */
    @Test
    void interruptedMultipleEntryPreservesOnlyCompletedStudents() {
        runConsole("8", "2", "5", "Mina", "mina@example.com", "Law", "92", "3", "Omar", "omar@example.com");
        assertEquals(List.of(new Student(1, new StudentDetails(5, "Mina", "mina@example.com", "Law", 92))),
                service.list());
    }

    /**
     * Checks that missing students produce a message and the menu remains available.
     */
    @Test
    void unknownIdReturnsToMenu() {
        String output = runConsole("4", "12", "5", "12", "2", "0");
        assertTrue(output.contains("No student found with ID 12."));
        assertTrue(output.contains("No student records yet."));
    }

    /**
     * Checks SQL error wrapping and recovery to the menu.
     *
     * @throws SQLException if the operation cannot be completed
     */
    @Test
    void jdbcFailureKeepsTheCauseAndReturnsToMenu() throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE students RENAME TO unavailable");
        }
        DataAccessException failure = assertThrows(DataAccessException.class, service::list);
        assertInstanceOf(SQLException.class, failure.getCause());
        String output = runConsole("2", "3", "1", "0");
        assertTrue(output.contains("Could not list students"));
        assertTrue(output.contains("Could not find student"));
    }

    /**
     * Runs the menu with scripted input and captures its output.
     *
     * @param lines the scripted input lines
     * @return the captured console output
     */
    private String runConsole(String... lines) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (Scanner input = new Scanner(String.join("\n", lines) + "\n");
             PrintStream output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            new StudentConsole(service, input, output).run();
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }
}
