package com.jspider.students.exception;

/**
 * Reports invalid student input or a duplicate value.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.model.StudentDetails
 */
public final class ValidationException extends IllegalArgumentException {
    /**
     * Creates an input validation error with the supplied message.
     *
     * @param message the message to display
     */
    public ValidationException(String message) {
        super(message);
    }
}
