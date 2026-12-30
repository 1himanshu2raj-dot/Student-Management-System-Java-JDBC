package com.jspider.students.exception;

/**
 * Reports that a requested student could not be found.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.service.StudentService
 */
public final class StudentNotFoundException extends RuntimeException {
    /**
     * Creates a missing-student error for a database ID.
     *
     * @param id the student database ID
     */
    public StudentNotFoundException(long id) {
        this("ID " + id);
    }

    /**
     * Creates a missing-student error for a lookup description.
     *
     * @param lookup the description of the failed lookup
     */
    public StudentNotFoundException(String lookup) {
        super("No student found with " + lookup + ".");
    }
}
