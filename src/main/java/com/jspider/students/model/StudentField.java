package com.jspider.students.model;

import com.jspider.students.exception.ValidationException;

import java.util.regex.Pattern;

/**
 * Defines text fields and their input validation rules.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.model.StudentDetails
 */
public enum StudentField {
    /** Student name. */
    /** Student name. */
    NAME("Name", 100),
    /** Student email address. */
    /** Student email address. */
    EMAIL("Email", 254),
    /** Course name. */
    /** Course name. */
    COURSE("Course", 100);

    /** Accepts letters, marks, spaces, apostrophes and hyphens. */
    /** Accepted name characters. */
    private static final Pattern NAME_FORMAT = Pattern.compile("[\\p{L}][\\p{L}\\p{M} '’-]*");
    /** Accepted course characters. */
    private static final Pattern COURSE_FORMAT = Pattern.compile("\\.?[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N} .+#&()/-]*");
    /** Basic email format. */
    private static final Pattern EMAIL_FORMAT = Pattern.compile(
            "[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9-]+\\.)+[A-Za-z]{2,}");
    /** Prompt label for this field. */
    private final String label;
    /** Maximum length in Unicode code points. */
    private final int maxLength;

    /**
     * Associates a field label with its maximum length.
     *
     * @param label the prompt label
     * @param maxLength the maximum number of characters
     */
    StudentField(String label, int maxLength) {
        this.label = label;
        this.maxLength = maxLength;
    }

    /**
     * Returns the label shown in prompts.
     *
     * @return the field label
     */
    public String label() {
        return label;
    }

    /**
     * Trims text and checks length, control characters and field format.
     *
     * @param input the text to validate
     * @return the trimmed, validated text
     */
    public String validate(String input) {
        String value = input == null ? "" : input.strip();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > maxLength) {
            throw new ValidationException(label + " must contain 1 to " + maxLength + " characters.");
        }
        if (value.codePoints().anyMatch(Character::isISOControl)) {
            throw new ValidationException(label + " cannot contain control characters.");
        }
        if (this == NAME && !NAME_FORMAT.matcher(value).matches()) {
            throw new ValidationException("Use letters, spaces, apostrophes or hyphens in a name.");
        }
        if (this == COURSE && !COURSE_FORMAT.matcher(value).matches()) {
            throw new ValidationException("Enter a valid course name such as B.Sc. Physics or C++.");
        }
        if (this == EMAIL && !EMAIL_FORMAT.matcher(value).matches()) {
            throw new ValidationException("Enter an email address such as name@example.com.");
        }
        return value;
    }
}
