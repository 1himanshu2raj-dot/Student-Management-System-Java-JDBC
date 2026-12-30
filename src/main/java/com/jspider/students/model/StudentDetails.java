package com.jspider.students.model;

import com.jspider.students.exception.ValidationException;

import java.util.Locale;

/**
 * Validates the five values supplied when creating or editing a student.
 *
 * @param rollNumber the student roll number
 * @param name the person name
 * @param email the email address
 * @param course the course name
 * @param marks the marks on a 0 to 100 scale
 * @author Himanshu Raj
 * @see com.jspider.students.model.StudentField
 */
public record StudentDetails(int rollNumber, String name, String email, String course, double marks) {
    /**
     * Validates and normalizes the values supplied by the user.
     *
     * @param rollNumber the student roll number
     * @param name the person name
     * @param email the email address
     * @param course the course name
     * @param marks the marks on a 0 to 100 scale
     */
    public StudentDetails {
        requireRollNumber(rollNumber);
        name = StudentField.NAME.validate(name);
        email = StudentField.EMAIL.validate(email).toLowerCase(Locale.ROOT);
        course = StudentField.COURSE.validate(course);
        requireMarks(marks);
    }

    /**
     * Checks that the roll number is positive.
     *
     * @param number the positive roll number
     * @return the validated roll number
     */
    public static int requireRollNumber(int number) {
        if (number <= 0) {
            throw new ValidationException("Roll number must be positive.");
        }
        return number;
    }

    /**
     * Checks that marks are finite and between zero and 100.
     *
     * @param marks the marks on a 0 to 100 scale
     * @return the validated marks
     */
    public static double requireMarks(double marks) {
        if (!Double.isFinite(marks) || marks < 0 || marks > 100) {
            throw new ValidationException("Marks must be between 0 and 100.");
        }
        return marks;
    }
}
