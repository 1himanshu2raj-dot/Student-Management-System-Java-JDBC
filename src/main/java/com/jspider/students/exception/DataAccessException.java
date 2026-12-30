package com.jspider.students.exception;

import java.sql.SQLException;

/**
 * Reports a failed database operation while retaining the SQL cause.
 *
 * @author Himanshu Raj
 * @see java.sql.SQLException
 */
public final class DataAccessException extends RuntimeException {
    /**
     * Wraps a failed SQL operation and preserves its cause.
     *
     * @param operation the description of the failed operation
     * @param cause the original SQL exception
     */
    public DataAccessException(String operation, SQLException cause) {
        super("Could not " + operation + " (SQL state " + cause.getSQLState() + "). "
                + "Check the MySQL connection, credentials and schema.", cause);
    }
}
