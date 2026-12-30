package com.jspider.students.config;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Creates the student table and upgrades supported older layouts on request.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.repository.JdbcStudentRepository
 */
public final class DatabaseInitializer {
    /**
     * Prevents instantiation of this setup utility.
     */
    private DatabaseInitializer() {
    }

    /**
     * Creates a missing table and checks whether an existing table needs an upgrade.
     *
     * @param source the database data source
     * @throws SQLException if the operation cannot be completed
     */
    public static void initialize(DataSource source) throws SQLException {
        prepareTable(source, false);
    }

    /**
     * Creates or upgrades the student table using the supported layouts.
     *
     * @param source the database data source
     * @throws SQLException if the operation cannot be completed
     */
    public static void upgrade(DataSource source) throws SQLException {
        prepareTable(source, true);
    }

    /**
     * Inspects the current schema and applies permitted table changes.
     *
     * @param source the database data source
     * @param allowUpgrade whether changes to an existing table are permitted
     * @throws SQLException if the operation cannot be completed
     */
    private static void prepareTable(DataSource source, boolean allowUpgrade) throws SQLException {
        try (Connection connection = source.getConnection();
             Statement statement = connection.createStatement()) {
            // An existing, up-to-date installation needs only normal CRUD privileges.
            Map<String, String> keys = new HashMap<>();
            Map<String, Long> lengths = new HashMap<>();
            try (ResultSet columns = statement.executeQuery("""
                    SELECT COLUMN_NAME, COLUMN_KEY, CHARACTER_MAXIMUM_LENGTH FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'students'
                    """)) {
                while (columns.next()) {
                    String column = columns.getString("COLUMN_NAME");
                    keys.put(column, columns.getString("COLUMN_KEY"));
                    lengths.put(column, columns.getLong("CHARACTER_MAXIMUM_LENGTH"));
                }
            }
            if (keys.isEmpty()) {
                statement.executeUpdate(tableDefinition());
            } else {
                upgrade(statement, keys, lengths, uniqueColumns(statement), allowUpgrade);
            }
        }
    }

    /**
     * Finds columns protected by a single-column unique index.
     *
     * @param statement the JDBC statement
     * @return the names of individually unique columns
     * @throws SQLException if index metadata cannot be read
     */
    private static Set<String> uniqueColumns(Statement statement) throws SQLException {
        Set<String> columns = new HashSet<>();
        try (ResultSet indexes = statement.executeQuery("""
                SELECT MIN(COLUMN_NAME) AS COLUMN_NAME
                FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'students' AND NON_UNIQUE = 0
                GROUP BY INDEX_NAME HAVING COUNT(*) = 1
                """)) {
            while (indexes.next()) {
                columns.add(indexes.getString("COLUMN_NAME"));
            }
        }
        return columns;
    }

    /**
     * Reads the CREATE TABLE statement from the bundled schema file.
     *
     * @return the table creation SQL
     */
    private static String tableDefinition() {
        // Use only the table DDL. The configured JDBC URL selects the database.
        try (var resource = DatabaseInitializer.class.getResourceAsStream("/schema.sql")) {
            if (resource == null) {
                throw new IllegalStateException("Missing schema.sql. Rebuild with mvn package.");
            }
            String schema = new String(resource.readAllBytes(), StandardCharsets.UTF_8);
            int start = schema.indexOf("CREATE TABLE");
            if (start < 0) {
                throw new IllegalStateException("Missing students table definition in schema.sql.");
            }
            return schema.substring(start);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the bundled schema.sql.", e);
        }
    }

    /**
     * Builds and applies the required changes when upgrades are allowed.
     *
     * @param statement the JDBC statement
     * @param keys column names and their key metadata
     * @param lengths column names and maximum character lengths
     * @param uniqueColumns columns with a single-column unique index
     * @param allowUpgrade whether changes to an existing table are permitted
     * @throws SQLException if the operation cannot be completed
     */
    private static void upgrade(Statement statement, Map<String, String> keys, Map<String, Long> lengths,
                                Set<String> uniqueColumns, boolean allowUpgrade)
            throws SQLException {
        boolean hasId = keys.containsKey("id");
        boolean hasRoll = keys.containsKey("rollno");
        boolean knownId = hasId && uniqueColumns.contains("id");
        boolean knownRollTable = !hasId && "PRI".equals(keys.get("rollno")) && keys.containsKey("marks")
                && lengths.getOrDefault("email", 0L) == 100 && lengths.getOrDefault("course", 0L) == 50;
        if (!keys.keySet().containsAll(Set.of("name", "email", "course")) || !(knownId || knownRollTable)) {
            throw new IllegalStateException("Unrecognized students table. Check STUDENT_DB_URL and schema.sql.");
        }

        List<String> changes = new ArrayList<>();
        if (!hasId) {
            // The roll-number based version keeps its original primary key.
            changes.add("ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT UNIQUE");
            changes.add("MODIFY email VARCHAR(254) NULL");
            changes.add("MODIFY course VARCHAR(100) NULL");
        }
        if (!hasRoll) {
            changes.add("ADD COLUMN rollno INT NULL CHECK (rollno > 0)");
        }
        if (!keys.containsKey("marks")) {
            changes.add("ADD COLUMN marks DOUBLE NULL CHECK (marks BETWEEN 0 AND 100)");
        }
        if (!uniqueColumns.contains("rollno")) {
            changes.add("ADD CONSTRAINT uq_students_rollno UNIQUE (rollno)");
        }
        if (!uniqueColumns.contains("email")) {
            changes.add("ADD CONSTRAINT uq_students_email UNIQUE (email)");
        }

        if (!changes.isEmpty()) {
            if (!allowUpgrade) {
                throw new IllegalStateException("The students table needs an upgrade. Back up the database, "
                        + "then run the app with --upgrade.");
            }
            try {
                // One MySQL ALTER with fixed clauses preserves IDs and all existing rows.
                statement.executeUpdate("ALTER TABLE students " + String.join(", ", changes));
            } catch (SQLException e) {
                if (e.getErrorCode() == 1062) {
                    throw new IllegalStateException("Duplicate roll numbers or emails prevent the upgrade. "
                            + "Review conflicting rows as described in README.md.", e);
                }
                throw e;
            }
        }
    }

}
