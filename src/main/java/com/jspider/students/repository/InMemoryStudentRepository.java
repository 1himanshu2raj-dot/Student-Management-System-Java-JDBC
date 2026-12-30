package com.jspider.students.repository;

import com.jspider.students.exception.ValidationException;
import com.jspider.students.model.Student;
import com.jspider.students.model.StudentDetails;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Stores students for one console session without MySQL.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.repository.StudentRepository
 */
public final class InMemoryStudentRepository implements StudentRepository {
    /** Students indexed by their stable IDs. */
    private final Map<Long, Student> students = new LinkedHashMap<>();
    /** Next ID to assign within this session. */
    private long nextId = 1;

    /** Creates an empty session-only repository. */
    public InMemoryStudentRepository() {
    }

    /**
     * Adds a student and returns the stored record with its generated ID.
     *
     * @param details the validated student details
     * @return the newly stored student
     */
    @Override
    public Student add(StudentDetails details) {
        checkUnique(details.rollNumber(), details.email(), 0);
        Student student = new Student(nextId++, details);
        students.put(student.id(), student);
        return student;
    }

    /**
     * Retrieves all students in ascending ID order.
     *
     * @return an unmodifiable snapshot of the students
     */
    @Override
    public List<Student> findAll() {
        return List.copyOf(students.values());
    }

    /**
     * Looks up a student by the stable database ID.
     *
     * @param id the student database ID
     * @return the matching student, or an empty result
     */
    @Override
    public Optional<Student> findById(long id) {
        return Optional.ofNullable(students.get(id));
    }

    /**
     * Looks up a student by roll number.
     *
     * @param rollNumber the student roll number
     * @return the matching student, or an empty result
     */
    @Override
    public Optional<Student> findByRollNumber(int rollNumber) {
        return students.values().stream()
                .filter(s -> s.rollNumber() != null && s.rollNumber() == rollNumber)
                .findFirst();
    }

    /**
     * Looks up a student by email without regard to case.
     *
     * @param email the email address
     * @return the matching student, or an empty result
     */
    @Override
    public Optional<Student> findByEmail(String email) {
        return students.values().stream()
                .filter(s -> s.email() != null && s.email().equalsIgnoreCase(email))
                .findFirst();
    }

    /**
     * Counts the stored students.
     *
     * @return the number of stored students
     */
    @Override
    public long count() {
        return students.size();
    }

    /**
     * Rejects a roll number or email used by a different student.
     *
     * @param rollNumber the student roll number
     * @param email the email address
     * @param currentId the ID to exclude from the duplicate check, or zero for a new student
     */
    private void checkUnique(int rollNumber, String email, long currentId) {
        if (findByRollNumber(rollNumber).filter(s -> s.id() != currentId).isPresent()) {
            throw new ValidationException("Roll number already exists.");
        }
        if (findByEmail(email).filter(s -> s.id() != currentId).isPresent()) {
            throw new ValidationException("Email already exists.");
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
        if (!students.containsKey(student.id())) {
            return false;
        }
        StudentDetails details = student.detailsForUpdate();
        checkUnique(details.rollNumber(), details.email(), student.id());
        return students.replace(student.id(), new Student(student.id(), details)) != null;
    }

    /**
     * Deletes the student with the given ID.
     *
     * @param id the student database ID
     * @return true if a record was deleted
     */
    @Override
    public boolean delete(long id) {
        return students.remove(id) != null;
    }
}
