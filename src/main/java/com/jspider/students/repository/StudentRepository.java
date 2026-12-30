package com.jspider.students.repository;

import com.jspider.students.model.Student;
import com.jspider.students.model.StudentDetails;

import java.util.List;
import java.util.Optional;

/**
 * Defines the storage operations used by the student service.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.service.StudentService
 */
public interface StudentRepository {
    /**
     * Adds a student and returns the stored record with its generated ID.
     *
     * @param details the validated student details
     * @return the newly stored student
     */
    Student add(StudentDetails details);

    /**
     * Retrieves all students in ascending ID order.
     *
     * @return an unmodifiable snapshot of the students
     */
    List<Student> findAll();

    /**
     * Looks up a student by the stable database ID.
     *
     * @param id the student database ID
     * @return the matching student, or an empty result
     */
    Optional<Student> findById(long id);

    /**
     * Looks up a student by roll number.
     *
     * @param rollNumber the student roll number
     * @return the matching student, or an empty result
     */
    Optional<Student> findByRollNumber(int rollNumber);

    /**
     * Looks up a student by email without regard to case.
     *
     * @param email the email address
     * @return the matching student, or an empty result
     */
    Optional<Student> findByEmail(String email);

    /**
     * Counts the stored students.
     *
     * @return the number of stored students
     */
    long count();

    /**
     * Replaces the fields of the student with the matching ID.
     *
     * @param student the student record
     * @return true if a record was updated
     */
    boolean update(Student student);

    /**
     * Deletes the student with the given ID.
     *
     * @param id the student database ID
     * @return true if a record was deleted
     */
    boolean delete(long id);
}
