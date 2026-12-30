package com.jspider.students.model;

/**
 * Holds the shared name and email fields for a person.
 *
 * @author Himanshu Raj
 * @see com.jspider.students.model.Student
 */
public abstract class Person {
    /** Name shared by person records. */
    private final String name;
    /** Email address shared by person records. */
    private final String email;

    /**
     * Initializes the shared person fields.
     *
     * @param name the person name
     * @param email the email address
     */
    protected Person(String name, String email) {
        this.name = name;
        this.email = email;
    }

    /**
     * Returns the person name.
     *
     * @return the person name
     */
    public final String name() {
        return name;
    }

    /**
     * Returns the person email.
     *
     * @return the email address, or null if absent in a legacy record
     */
    public final String email() {
        return email;
    }

    /**
     * Returns a label suitable for confirming an action.
     *
     * @return the label for confirming an action
     */
    public abstract String displayLabel();
}
