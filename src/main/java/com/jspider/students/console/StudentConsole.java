package com.jspider.students.console;

import com.jspider.students.exception.DataAccessException;
import com.jspider.students.exception.StudentNotFoundException;
import com.jspider.students.exception.ValidationException;
import com.jspider.students.model.Student;
import com.jspider.students.model.StudentDetails;
import com.jspider.students.model.StudentField;
import com.jspider.students.service.StudentService;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;

/**
 * Runs the menu and displays results from the student service.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.service.StudentService
 */
public final class StudentConsole {
    /** Menu choices shown before each action. */
    private static final String MENU = """

            ----- Student Menu -----
             1. Add student
             2. View all students
             3. Find student
             4. Update student
             5. Delete student
             6. Search by name
             7. Course roster
             8. Add multiple students
             9. Find by roll number
            10. Find by email
            11. Total students
             0. Exit
            """;

    /** Handles student operations requested by the menu. */
    private final StudentService service;
    /** Reads and validates user input. */
    private final ConsoleInput input;
    /** Receives the menu and record output. */
    private final PrintStream out;

    /**
     * Creates the menu using the supplied service and console streams.
     *
     * @param service the student service
     * @param scanner the input scanner
     * @param out the output stream
     */
    public StudentConsole(StudentService service, Scanner scanner, PrintStream out) {
        this.service = service;
        this.input = new ConsoleInput(scanner, out, service);
        this.out = out;
    }

    /**
     * Runs the menu until the user exits or input closes.
     */
    public void run() {
        out.println("JSPider Student Management System");
        while (true) {
            out.print(MENU);
            try {
                switch (input.prompt("Choice: ")) {
                    case "1" -> add();
                    case "2" -> display(service.list());
                    case "3" -> selectStudent();
                    case "4" -> update();
                    case "5" -> delete();
                    case "6" -> search();
                    case "7" -> courseRoster();
                    case "8" -> addMultiple();
                    case "9" -> display(List.of(service.findByRollNumber(input.rollNumber())));
                    case "10" -> display(List.of(service.findByEmail(input.field(StudentField.EMAIL, null))));
                    case "11" -> out.println("Total students: " + service.count());
                    case "0" -> {
                        out.println("Goodbye!");
                        return;
                    }
                    default -> out.println("Enter a number from 0 to 11.");
                }
            } catch (ValidationException | StudentNotFoundException | DataAccessException e) {
                out.println(e.getMessage());
            } catch (NoSuchElementException endOfInput) {
                out.println("\nInput closed.");
                return;
            }
        }
    }

    /**
     * Collects and saves one student.
     */
    private void add() {
        Student student = service.add(input.details());
        out.println("Added student with ID " + student.id() + ".");
    }

    /**
     * Collects and saves each requested student separately.
     */
    private void addMultiple() {
        int count = input.count();
        out.println("Each student is saved as soon as all five fields are complete.");
        for (int i = 0; i < count; i++) {
            out.printf("%nStudent %d of %d%n", i + 1, count);
            add();
        }
    }

    /**
     * Looks up and displays the student selected by the user.
     *
     * @return the selected student
     */
    private Student selectStudent() {
        Student student = input.selectStudent();
        display(List.of(student));
        return student;
    }

    /**
     * Displays the selected student and saves confirmed field changes.
     */
    private void update() {
        Student current = selectStudent();
        Optional<StudentDetails> edited = input.edit(current);
        if (edited.isEmpty()) {
            out.println("Update cancelled.");
            return;
        }
        if (new Student(current.id(), edited.get()).equals(current)) {
            out.println("No changes made.");
            return;
        }
        service.update(current.id(), edited.get());
        out.println("Updated student " + current.id() + ".");
    }

    /**
     * Displays the selected student and requests confirmation before deletion.
     */
    private void delete() {
        Student selected = selectStudent();
        long id = selected.id();
        String answer = input.prompt("Delete " + selected.displayLabel() + "? [y/N] ");
        if (answer.equalsIgnoreCase("y") || answer.equalsIgnoreCase("yes")) {
            service.delete(id);
            out.println("Deleted student " + id + ".");
        } else {
            out.println("Deletion cancelled.");
        }
    }

    /**
     * Prompts for a name and displays matching students.
     */
    private void search() {
        List<Student> matches = service.searchByName(input.prompt("Name or part of name: "));
        if (matches.isEmpty()) {
            out.println("No matching students.");
        } else {
            display(matches);
        }
    }

    /**
     * Displays the number and IDs of students in each course.
     */
    private void courseRoster() {
        Map<String, Set<Long>> roster = service.courseRoster();
        if (roster.isEmpty()) {
            out.println("No student records yet.");
            return;
        }
        out.printf("%-24s  %5s  %s%n", "Course", "Count", "Student IDs");
        roster.forEach((course, ids) -> out.printf("%-24s  %5d  %s%n", course, ids.size(), ids));
    }

    /**
     * Prints student records in a table.
     *
     * @param students the student records to display
     */
    private void display(List<Student> students) {
        if (students.isEmpty()) {
            out.println("No student records yet.");
            return;
        }
        String format = "%-5s  %-8s  %-18s  %-26s  %-15s  %6s%n";
        out.printf(format, "ID", "Roll No", "Name", "Email", "Course", "Marks");
        for (Student student : students) {
            String marks = student.marks() == null ? "-" : String.format(Locale.ROOT, "%.2f", student.marks());
            out.printf(format, student.id(), student.rollNumber() == null ? "-" : student.rollNumber(),
                    student.name(), student.email() == null ? "-" : student.email(),
                    student.course() == null ? "-" : student.course(), marks);
        }
    }
}
