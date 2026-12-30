package com.jspider.students.console;

import com.jspider.students.exception.ValidationException;
import com.jspider.students.model.Student;
import com.jspider.students.model.StudentDetails;
import com.jspider.students.model.StudentField;
import com.jspider.students.service.StudentService;

import java.io.PrintStream;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Reads and validates console input, including edits to existing records.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.console.StudentConsole
 */
final class ConsoleInput {
    /** Reads complete lines from the current input source. */
    private final Scanner scanner;
    /** Displays prompts and validation messages. */
    private final PrintStream out;
    /** Checks student identifiers and duplicate values. */
    private final StudentService service;

    /**
     * Connects the input reader to the output stream and student service.
     *
     * @param scanner the input scanner
     * @param out the output stream
     * @param service the student service
     */
    ConsoleInput(Scanner scanner, PrintStream out, StudentService service) {
        this.scanner = scanner;
        this.out = out;
        this.service = service;
    }

    /**
     * Prints a prompt and reads a trimmed line, removing a leading byte order mark.
     *
     * @param message the message to display
     * @return the trimmed input line
     */
    String prompt(String message) {
        out.print(message);
        out.flush();
        // PowerShell can prefix redirected input with a UTF-8 byte order mark.
        String line = scanner.nextLine();
        if (line.startsWith("\uFEFF")) {
            line = line.substring(1);
        }
        return line.strip();
    }

    /**
     * Reads an ID or an R-prefixed roll number and looks up the student.
     *
     * @return the selected student
     */
    Student selectStudent() {
        return read("Student ID or R followed by roll number (e.g. R42): ", text -> {
            if (text.startsWith("R") || text.startsWith("r")) {
                return service.findByRollNumber(Integer.parseInt(text.substring(1).strip()));
            }
            return service.findById(Long.parseLong(text));
        });
    }

    /**
     * Prompts for a positive roll number.
     *
     * @return a positive roll number
     */
    int rollNumber() {
        return read("Roll number: ", text -> StudentDetails.requireRollNumber(Integer.parseInt(text)));
    }

    /**
     * Prompts for the number of students to enter.
     *
     * @return the requested student count
     */
    int count() {
        return read("How many students? ", text -> {
            int count = Integer.parseInt(text);
            if (count <= 0) {
                throw new ValidationException("Enter at least one student.");
            }
            return count;
        });
    }

    /**
     * Collects all required fields for a new student.
     *
     * @return the validated student details
     */
    StudentDetails details() {
        return new StudentDetails(availableRoll(null, 0), field(StudentField.NAME, null),
                availableEmail(null, 0), field(StudentField.COURSE, null), marks(null));
    }

    /**
     * Collects the selected changes, keeping existing values when Enter is pressed.
     *
     * @param current the current value or record, or null when no value exists
     * @return the edited details, or an empty result if cancelled
     */
    Optional<StudentDetails> edit(Student current) {
        out.println("1. Name     2. Email      3. Course     4. Marks");
        out.println("5. Cancel   6. All fields 7. Roll number");
        int choice = read("What do you want to update? ", text -> {
            int field = Integer.parseInt(text);
            if (field < 1 || field > 7) {
                throw new ValidationException("Select a number from 1 to 7.");
            }
            return field;
        });
        if (choice == 5) {
            return Optional.empty();
        }
        out.println("Press Enter to keep a value. Fill in any missing fields.");
        boolean all = choice == 6;
        Integer roll = current.rollNumber();
        String name = current.name();
        String email = current.email();
        String course = current.course();
        Double marks = current.marks();
        if (all || choice == 7 || roll == null) {
            roll = availableRoll(roll, current.id());
        }
        if (all || choice == 1) {
            name = field(StudentField.NAME, name);
        }
        if (all || choice == 2 || email == null) {
            email = availableEmail(email, current.id());
        }
        if (all || choice == 3 || course == null) {
            course = field(StudentField.COURSE, course);
        }
        if (all || choice == 4 || marks == null) {
            marks = marks(marks);
        }
        return Optional.of(new StudentDetails(roll, name, email, course, marks));
    }

    /**
     * Reads a roll number and checks that another student does not use it.
     *
     * @param current the current value or record, or null when no value exists
     * @param id the student database ID
     * @return the available roll number
     */
    private int availableRoll(Integer current, long id) {
        return read("Roll number: ", text -> text.isEmpty() && current != null
                ? current : service.availableRollNumber(Integer.parseInt(text), id));
    }

    /**
     * Reads an email and checks that another student does not use it.
     *
     * @param current the current value or record, or null when no value exists
     * @param id the student database ID
     * @return the available email address
     */
    private String availableEmail(String current, long id) {
        return read("Email: ", text -> text.isEmpty() && current != null
                ? current : service.availableEmail(text, id));
    }

    /**
     * Reads finite marks between zero and 100, or keeps the current value.
     *
     * @param current the current value or record, or null when no value exists
     * @return the validated marks
     */
    private double marks(Double current) {
        return read("Marks (0-100): ", text -> {
            if (text.isEmpty() && current != null) {
                return current;
            }
            try {
                return StudentDetails.requireMarks(Double.parseDouble(text));
            } catch (NumberFormatException e) {
                throw new ValidationException("Enter numeric marks from 0 to 100.");
            }
        });
    }

    /**
     * Reads and validates a text field, optionally keeping its current value.
     *
     * @param field the text field to validate
     * @param current the current value or record, or null when no value exists
     * @return the validated or retained text
     */
    String field(StudentField field, String current) {
        return read(field.label() + ": ", text ->
                text.isEmpty() && current != null ? current : field.validate(text));
    }

    /**
     * Repeats a prompt until the parser accepts the input.
     *
     * @param <T> the parsed value type
     * @param message the message to display
     * @param parse the function that converts and validates input
     * @return the parsed value
     */
    private <T> T read(String message, Function<String, T> parse) {
        while (true) {
            try {
                return parse.apply(prompt(message));
            } catch (NumberFormatException e) {
                out.println("Enter a positive whole number.");
            } catch (ValidationException e) {
                out.println(e.getMessage());
            }
        }
    }
}
