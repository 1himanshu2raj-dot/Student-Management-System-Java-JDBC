package com.jspider.students;

import com.jspider.students.config.DatabaseConfig;
import com.jspider.students.config.DatabaseInitializer;
import com.jspider.students.console.StudentConsole;
import com.jspider.students.repository.InMemoryStudentRepository;
import com.jspider.students.repository.JdbcStudentRepository;
import com.jspider.students.repository.StudentRepository;
import com.jspider.students.service.StudentService;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

/**
 * Starts the console application and selects MySQL or session-only storage.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.config.DatabaseConfig
 */
public final class Main {
    /** Prevents creation of an application entry point instance. */
    private Main() {
    }

    /**
     * Starts the application or runs a database command.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        String mode = args.length == 0 ? "" : args[0];
        if (args.length > 1 || !(mode.isEmpty() || mode.equals("--memory")
                || mode.equals("--check") || mode.equals("--upgrade"))) {
            System.err.println("Usage: java -jar student-management.jar [--memory|--check|--upgrade]");
            System.exit(2);
        }

        try {
            StudentRepository repository;
            if (mode.equals("--memory")) {
                System.out.println("Memory mode. Records are lost when you exit.");
                repository = new InMemoryStudentRepository();
            } else {
                DataSource database = DatabaseConfig.mysql(!mode.equals("--check"));
                if (mode.equals("--check")) {
                    checkConnection(database);
                    return;
                }
                if (mode.equals("--upgrade")) {
                    DatabaseInitializer.upgrade(database);
                    System.out.println("Student table is ready.");
                    return;
                }
                DatabaseInitializer.initialize(database);
                repository = new JdbcStudentRepository(database);
            }

            try (Scanner input = new Scanner(System.in)) {
                new StudentConsole(new StudentService(repository), input, System.out).run();
            }
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        } catch (SQLException e) {
            System.err.println("MySQL error (SQL state " + e.getSQLState() + ", code "
                    + e.getErrorCode() + "): " + e.getMessage());
            System.err.println("Check the MySQL server and account settings in README.md.");
            System.exit(1);
        }
    }

    /**
     * Opens a connection and prints the selected database name.
     *
     * @param database the configured database data source
     * @throws SQLException if the operation cannot be completed
     */
    private static void checkConnection(DataSource database) throws SQLException {
        try (Connection connection = database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT DATABASE()")) {
            result.next();
            System.out.println("Connected to MySQL database: " + result.getString(1));
        }
    }
}
