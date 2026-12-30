package com.jspider.students.config;

import com.mysql.cj.jdbc.MysqlDataSource;

import javax.sql.DataSource;
import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Builds the MySQL data source from environment settings and a password prompt.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.config.DatabaseInitializer
 */
public final class DatabaseConfig {
    /** Local database used when STUDENT_DB_URL is unset. */
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/student_management";

    /**
     * Prevents instantiation of this configuration utility.
     */
    private DatabaseConfig() {
    }

    /**
     * Configures a MySQL data source using the process environment.
     *
     * @param createDatabase whether the driver may create the database
     * @return the configured MySQL data source
     * @throws SQLException if the operation cannot be completed
     */
    public static DataSource mysql(boolean createDatabase) throws SQLException {
        String user = System.getenv().getOrDefault("STUDENT_DB_USER", "root");
        MysqlDataSource source = new MysqlDataSource();
        source.setURL(System.getenv().getOrDefault("STUDENT_DB_URL", DEFAULT_URL));
        source.setCreateDatabaseIfNotExist(createDatabase);
        source.setUser(user);
        source.setPassword(readPassword(user));
        return source;
    }

    /**
     * Reads the password from the environment or a hidden terminal prompt.
     *
     * @param user the MySQL username
     * @return the password supplied by the environment or terminal
     */
    private static String readPassword(String user) {
        String password = System.getenv("STUDENT_DB_PASSWORD");
        if (password != null) {
            return password;
        }
        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException("Set STUDENT_DB_PASSWORD or use an interactive terminal.");
        }
        char[] typed = console.readPassword("MySQL password for %s: ", user);
        if (typed == null) {
            throw new IllegalStateException("Password entry cancelled.");
        }
        try {
            return new String(typed);
        } finally {
            Arrays.fill(typed, '\0');
        }
    }
}
