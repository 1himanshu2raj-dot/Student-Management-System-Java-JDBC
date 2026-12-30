package com.jspider.students.service;

import com.jspider.students.exception.StudentNotFoundException;
import com.jspider.students.exception.ValidationException;
import com.jspider.students.model.Student;
import com.jspider.students.model.StudentDetails;
import com.jspider.students.model.StudentField;
import com.jspider.students.repository.StudentRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Coordinates student operations, lookups and course summaries.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.repository.StudentRepository
 */
public final class StudentService {
    /** Sorts names without regard to case and breaks ties by ID. */
    private static final Comparator<Student> BY_NAME = Comparator
            .comparing(Student::name, String.CASE_INSENSITIVE_ORDER)
            .thenComparingLong(Student::id);

    /** Storage used for student operations. */
    private final StudentRepository repository;

    /**
     * Creates the service with the chosen storage implementation.
     *
     * @param repository the student storage implementation
     */
    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    /**
     * Saves validated details through the repository.
     *
     * @param details the validated student details
     * @return the newly stored student
     */
    public Student add(StudentDetails details) {
        return repository.add(details);
    }

    /**
     * Returns all students in ID order.
     *
     * @return the student snapshot in ID order
     */
    public List<Student> list() {
        return repository.findAll();
    }

    /**
     * Finds a student by ID or reports a missing record.
     *
     * @param id the student database ID
     * @return the matching student
     */
    public Student findById(long id) {
        return repository.findById(Student.requirePositiveId(id))
                .orElseThrow(() -> new StudentNotFoundException(id));
    }

    /**
     * Finds a student by roll number or reports a missing record.
     *
     * @param rollNumber the student roll number
     * @return the matching student
     */
    public Student findByRollNumber(int rollNumber) {
        return repository.findByRollNumber(StudentDetails.requireRollNumber(rollNumber))
                .orElseThrow(() -> new StudentNotFoundException("roll number " + rollNumber));
    }

    /**
     * Finds a student by email or reports a missing record.
     *
     * @param email the email address
     * @return the matching student
     */
    public Student findByEmail(String email) {
        return repository.findByEmail(StudentField.EMAIL.validate(email))
                .orElseThrow(() -> new StudentNotFoundException("that email address"));
    }

    /**
     * Returns the total number of stored students.
     *
     * @return the student count
     */
    public long count() {
        return repository.count();
    }

    /**
     * Checks that a positive roll number is not used by another student.
     *
     * @param number the positive roll number
     * @param currentId the ID to exclude from the duplicate check, or zero for a new student
     * @return the validated available roll number
     */
    public int availableRollNumber(int number, long currentId) {
        StudentDetails.requireRollNumber(number);
        if (repository.findByRollNumber(number).filter(s -> s.id() != currentId).isPresent()) {
            throw new ValidationException("Roll number already exists. Enter a different roll number.");
        }
        return number;
    }

    /**
     * Validates an email and checks that no other student uses it.
     *
     * @param email the email address
     * @param currentId the ID to exclude from the duplicate check, or zero for a new student
     * @return the validated available email
     */
    public String availableEmail(String email, long currentId) {
        String value = StudentField.EMAIL.validate(email);
        if (repository.findByEmail(value).filter(s -> s.id() != currentId).isPresent()) {
            throw new ValidationException("Email already exists. Enter a different email address.");
        }
        return value;
    }

    /**
     * Saves new details for the student with the supplied ID.
     *
     * @param id the student database ID
     * @param details the validated student details
     */
    public void update(long id, StudentDetails details) {
        if (!repository.update(new Student(id, details))) {
            throw new StudentNotFoundException(id);
        }
    }

    /**
     * Deletes the student with the supplied ID.
     *
     * @param id the student database ID
     */
    public void delete(long id) {
        if (!repository.delete(Student.requirePositiveId(id))) {
            throw new StudentNotFoundException(id);
        }
    }

    /**
     * Finds partial name matches without regard to case and sorts them by name and ID.
     *
     * @param query the name or part of a name to search for
     * @return the sorted matching students
     */
    public List<Student> searchByName(String query) {
        if (query == null || query.isBlank()) {
            throw new ValidationException("Enter all or part of a name.");
        }
        String term = query.strip().toLowerCase(Locale.ROOT);
        return list().stream()
                .filter(student -> student.name().toLowerCase(Locale.ROOT).contains(term))
                .sorted(BY_NAME)
                .toList();
    }

    /**
     * Groups student IDs by course in case-insensitive alphabetical order.
     *
     * @return the sorted map of courses to student IDs
     */
    public Map<String, Set<Long>> courseRoster() {
        return list().stream().collect(Collectors.groupingBy(
                s -> s.course() == null ? "(no course)" : s.course(),
                () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER),
                Collectors.mapping(Student::id, Collectors.toCollection(TreeSet::new))));
    }
}
