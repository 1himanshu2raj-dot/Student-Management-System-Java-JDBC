package com.jspider.students;

import com.jspider.students.exception.StudentNotFoundException;
import com.jspider.students.exception.ValidationException;
import com.jspider.students.model.Person;
import com.jspider.students.model.Student;
import com.jspider.students.model.StudentDetails;
import com.jspider.students.repository.InMemoryStudentRepository;
import com.jspider.students.service.StudentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests validation, lookup and collection behavior with in-memory storage.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.service.StudentService
 */
class StudentServiceTest {
    /** Service backed by a fresh in-memory repository for each test instance. */
    private final StudentService service = new StudentService(new InMemoryStudentRepository());

    /** Creates a JUnit test instance. */
    StudentServiceTest() {
    }

    /**
     * Checks that incomplete legacy records produce a validation error in memory.
     */
    @Test
    void incompleteRecordCannotBeSaved() {
        InMemoryStudentRepository repository = new InMemoryStudentRepository();
        Student saved = repository.add(new StudentDetails(7, "Ana", "ana@example.com", "Art", 90));
        Student incomplete = Student.fromStorage(saved.id(), null, "Ana", null, "Art", null);
        assertThrows(ValidationException.class, () -> repository.update(incomplete));
        assertEquals(saved, repository.findById(saved.id()).orElseThrow());
    }

    /**
     * Checks case-insensitive name search and ordering.
     */
    @Test
    void searchIsCaseInsensitiveAndOrdersSameNamesById() {
        Student first = service.add(new StudentDetails(101, "Zara", "first@example.com", "Art", 72));
        Student second = service.add(new StudentDetails(102, "Zara", "second@example.com", "Math", 0));
        Student third = service.add(new StudentDetails(103, "Aarav", "third@example.com", "Math", 100));
        service.add(new StudentDetails(104, "Leo", "other@example.com", "Math", 45.5));

        assertEquals(List.of(third, first, second), service.searchByName("  AR  "));
        assertTrue(service.searchByName("nobody").isEmpty());
        assertThrows(ValidationException.class, () -> service.searchByName(" "));
        Person selected = service.findByRollNumber(102);
        assertTrue(selected.displayLabel().contains("roll 102"));
    }

    /**
     * Checks course grouping after updates and deletions.
     */
    @Test
    void rosterUsesSortedCoursesAndShowsUpdatesAndDeletions() {
        var first = service.add(new StudentDetails(11, "Kim", "kim@example.com", "Physics", 65));
        var second = service.add(new StudentDetails(12, "Raj", "raj@example.com", "Art", 82));
        var third = service.add(new StudentDetails(13, "Sam", "sam@example.com", "physics", 91));
        var roster = service.courseRoster();
        assertEquals(List.of("Art", "Physics"), List.copyOf(roster.keySet()));
        assertEquals(List.of(first.id(), third.id()), List.copyOf(roster.get("PHYSICS")));

        service.update(first.id(), new StudentDetails(11, first.name(), first.email(), "Art", 65));
        service.delete(third.id());
        assertEquals(List.of(first.id(), second.id()), List.copyOf(service.courseRoster().get("Art")));
        assertEquals(1, service.courseRoster().size());
    }

    /**
     * Checks that invalid IDs and missing records produce distinct errors.
     */
    @Test
    void missingRecordsAndInvalidIdsRaiseDifferentExceptions() {
        assertThrows(ValidationException.class, () -> service.findById(0));
        assertThrows(ValidationException.class, () -> service.delete(-1));
        assertThrows(ValidationException.class, () -> service.findByRollNumber(-1));
        assertThrows(StudentNotFoundException.class, () -> service.findById(42));
        assertThrows(StudentNotFoundException.class, () -> service.findByRollNumber(42));
        assertThrows(StudentNotFoundException.class, () -> service.findByEmail("unknown@example.org"));
        assertThrows(StudentNotFoundException.class, () -> service.delete(42));
        assertThrows(StudentNotFoundException.class, () -> service.update(42,
                new StudentDetails(1, "Lee", "lee@example.com", "Biology", 51)));
        assertEquals(0, service.count());
    }

    /**
     * Checks model validation when constructing details directly.
     */
    @Test
    void validationAppliesEvenWhenBypassingTheConsole() {
        assertThrows(ValidationException.class, () -> new StudentDetails(0, "Ria", "x@example.com", "Art", 20));
        assertThrows(ValidationException.class, () -> new StudentDetails(1, "   ", "x@example.com", "Art", 20));
        assertThrows(ValidationException.class, () -> new StudentDetails(1, "Ria9", "x@example.com", "Art", 20));
        assertThrows(ValidationException.class, () -> new StudentDetails(1, "Ria", "bad@", "Art", 20));
        assertThrows(ValidationException.class, () -> new StudentDetails(1, "Ria", "x@example.com", null, 20));
        assertThrows(ValidationException.class, () -> new StudentDetails(1, "Ria", "x@example.com", "@@@", 20));
        assertThrows(ValidationException.class,
                () -> new StudentDetails(1, "Ria", "x@example.com", "x".repeat(101), 20));
        assertEquals("Ria", new StudentDetails(1, " Ria ", "x@example.com", "Art", 20).name());
    }

    /**
     * Checks that out-of-range and non-finite marks are rejected.
     *
     * @param marks the marks on a 0 to 100 scale
     */
    @ParameterizedTest
    @ValueSource(doubles = {-0.001, 100.01, Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY})
    void rejectsInvalidMarks(double marks) {
        assertThrows(ValidationException.class, () -> new StudentDetails(1, "Ana", "a@example.org", "Art", marks));
    }

    /**
     * Checks session storage snapshots and ID generation.
     */
    @Test
    void memoryStorageStartsEmptyAndDoesNotReuseDeletedIds() {
        assertTrue(service.list().isEmpty());
        var details = new StudentDetails(1, "Mia", "mia@example.com", "History", 66);
        var first = service.add(details);
        var snapshot = service.list();
        service.delete(first.id());
        var second = service.add(details);
        assertTrue(second.id() > first.id());
        assertEquals(List.of(first), snapshot);
        assertEquals(List.of(second), service.list());
    }

    /**
     * Checks duplicate roll numbers and emails in memory storage.
     */
    @Test
    void duplicatesAreRejectedDuringInMemoryAddAndEdit() {
        var first = service.add(new StudentDetails(18, "Ada", "ada@example.org", "IT", 94));
        var second = service.add(new StudentDetails(19, "Ada", "other@example.org", "IT", 86));
        var sameRoll = new StudentDetails(18, "Sam", "new@example.org", "IT", 12);
        var sameEmail = new StudentDetails(20, "Sam", "ADA@example.org", "IT", 12);
        assertThrows(ValidationException.class, () -> service.add(sameRoll));
        assertThrows(ValidationException.class, () -> service.add(sameEmail));
        assertThrows(ValidationException.class, () -> service.update(second.id(), sameRoll));
        assertThrows(ValidationException.class, () -> service.update(second.id(), sameEmail));
        assertEquals(first, service.findByEmail("ADA@example.org"));
        assertEquals(second, service.findByRollNumber(19));
        assertEquals(2, service.count());
    }
}
