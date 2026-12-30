package com.jspider.students.model;

import com.jspider.students.exception.ValidationException;

import java.util.Objects;

/**
 * Represents a student record with a stable database ID.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.model.StudentDetails
 */
public final class Student extends Person {
    /** Stable identifier assigned by storage. */
    private final long id;
    /** User-entered roll number, or null for an incomplete legacy record. */
    private final Integer rollNumber;
    /** Course taken by the student. */
    private final String course;
    /** Marks on a 0 to 100 scale, or null for an incomplete legacy record. */
    private final Double marks;

    /**
     * Creates a student from validated details.
     *
     * @param id the student database ID
     * @param details the validated student details
     */
    public Student(long id, StudentDetails details) {
        this(id, details.rollNumber(), details.name(), details.email(), details.course(), details.marks());
    }

    // Rows from earlier versions can lack a roll number or marks. Do not invent either.
    /**
     * Restores a stored row, including nullable fields from older tables.
     *
     * @param id the student database ID
     * @param rollNumber the student roll number
     * @param name the person name
     * @param email the email address
     * @param course the course name
     * @param marks the marks on a 0 to 100 scale
     * @return the reconstructed student
     */
    public static Student fromStorage(long id, Integer rollNumber, String name, String email,
                                      String course, Double marks) {
        return new Student(id, rollNumber, name, email, course, marks);
    }

    /**
     * Validates this record before it is written back to storage.
     *
     * @return the complete, validated student details
     * @throws ValidationException if a legacy field is missing or invalid
     */
    public StudentDetails detailsForUpdate() {
        if (rollNumber == null || marks == null) {
            throw new ValidationException("Fill in the roll number and marks before saving.");
        }
        return new StudentDetails(rollNumber, name(), email(), course, marks);
    }

    /**
     * Initializes a stored student, allowing missing legacy fields.
     *
     * @param id the student database ID
     * @param rollNumber the student roll number
     * @param name the person name
     * @param email the email address
     * @param course the course name
     * @param marks the marks on a 0 to 100 scale
     */
    private Student(long id, Integer rollNumber, String name, String email, String course, Double marks) {
        super(name, email);
        this.id = requirePositiveId(id);
        this.rollNumber = rollNumber;
        this.course = course;
        this.marks = marks;
    }

    /**
     * Checks that the database ID is positive.
     *
     * @param id the student database ID
     * @return the validated ID
     */
    public static long requirePositiveId(long id) {
        if (id <= 0) {
            throw new ValidationException("Student ID must be positive.");
        }
        return id;
    }

    /**
     * Returns the stable database ID.
     *
     * @return the stable database ID
     */
    public long id() {
        return id;
    }

    /**
     * Returns the roll number, or null for an incomplete older record.
     *
     * @return the roll number, or null for an incomplete legacy record
     */
    public Integer rollNumber() {
        return rollNumber;
    }

    /**
     * Returns the course, which may be absent in older records.
     *
     * @return the course name, or null for an incomplete legacy record
     */
    public String course() {
        return course;
    }

    /**
     * Returns the marks, or null for an incomplete older record.
     *
     * @return the marks, or null for an incomplete legacy record
     */
    public Double marks() {
        return marks;
    }

    /**
     * Formats the name, ID and available roll number for confirmation.
     *
     * @return the confirmation label
     */
    @Override
    public String displayLabel() {
        return name() + " (ID " + id + (rollNumber == null ? "" : ", roll " + rollNumber) + ")";
    }

    /**
     * Compares all stored student fields for equality.
     *
     * @param other the object to compare
     * @return true if all student fields match
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof Student student && id == student.id
                && Objects.equals(rollNumber, student.rollNumber)
                && Objects.equals(name(), student.name()) && Objects.equals(email(), student.email())
                && Objects.equals(course, student.course) && Objects.equals(marks, student.marks);
    }

    /**
     * Computes a hash from the fields used by equals.
     *
     * @return the hash of the student fields
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, rollNumber, name(), email(), course, marks);
    }
}
