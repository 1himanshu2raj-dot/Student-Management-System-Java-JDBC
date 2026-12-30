CREATE SCHEMA IF NOT EXISTS student_management;
USE student_management;

CREATE TABLE IF NOT EXISTS students (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    rollno INT NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    course VARCHAR(100) NOT NULL,
    marks DOUBLE NOT NULL,
    CONSTRAINT uq_students_rollno UNIQUE (rollno),
    CONSTRAINT uq_students_email UNIQUE (email),
    CONSTRAINT chk_students_rollno CHECK (rollno > 0),
    CONSTRAINT chk_students_marks CHECK (marks BETWEEN 0 AND 100)
) DEFAULT CHARACTER SET utf8mb4;
