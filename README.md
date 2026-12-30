# JSPider Student Management System

A console application for managing student records using Core Java 17, JDBC,
MySQL and Maven. Users enter a roll number, name, email, course and marks.
MySQL assigns a stable ID to each record. Names can repeat, and roll numbers
and email addresses must be unique.

## What the project does

- Add one student or enter several students in a session.
- View, find, update and delete records by ID or roll number.
- Search by name or email, count students and view course rosters.
- Validate input, check duplicates and confirm deletions.
- Save records in MySQL or use a temporary in-memory mode for practice.

Marks must be finite numbers from 0 to 100. Roll numbers must be positive
whole numbers. Names and courses are limited to 100 characters and email
addresses to 254 characters.

## Install locally

The commands below work on Windows, Linux and macOS. The examples use
PowerShell syntax; see the short Unix-shell equivalent under each relevant
step.

### 1. Install the tools

Install a JDK version 17 or newer, Maven and MySQL 8. Use a MySQL version that
enforces CHECK constraints, such as MySQL 8.0.16 or newer. MySQL Workbench is
optional. Set JAVA_HOME to the JDK directory and add its bin directory and
Maven's bin directory to PATH.

Open PowerShell and check the tools.

```powershell
java -version
mvn -version
```

In a Linux or macOS shell, use `java -version` and `mvn -version` the same way.

Open the project folder containing `pom.xml`. In this workspace it is
`D:\student`. For an existing copy, use its actual folder path.

```powershell
cd D:\student
mvn clean package
```

On Linux or macOS, open the repository folder and run `mvn clean package`.

Maven compiles the code, runs the tests and builds
`target/student-management.jar`. The JAR includes the MySQL JDBC driver.
The first build needs internet access to download Maven dependencies.

### 2. Try the menu without MySQL

```powershell
java -jar .\target\student-management.jar --memory
```

On Linux or macOS, use `java -jar ./target/student-management.jar --memory`.

Memory mode starts empty and discards records when the process exits. Use
MySQL mode below to keep records between sessions.

### 3. Set up MySQL

Start the MySQL server. If MySQL is installed as the Windows service MySQL80,
an administrator can start it from an elevated PowerShell window.

```powershell
Start-Service MySQL80
```

Open MySQL Workbench or the MySQL command-line client with an administrator
account. If the client is on PATH, use the following command and enter the
administrator password when prompted.

```powershell
mysql -u root -p
```

Create the database and an application account. Replace the example password
with your own. Run these statements once, or skip account creation if the
account already exists.

```sql
CREATE DATABASE IF NOT EXISTS student_management CHARACTER SET utf8mb4;
CREATE USER 'student_app'@'localhost' IDENTIFIED BY 'replace-with-your-own-password';
GRANT CREATE, ALTER, SELECT, INSERT, UPDATE, DELETE
    ON student_management.* TO 'student_app'@'localhost';
```

The app creates the students table on first startup. You can also run
`schema.sql` manually to create a fresh database and table. It does not
upgrade existing tables. For normal use after setup, the account needs only
SELECT, INSERT, UPDATE and DELETE on the students table.

The default connection uses `localhost:3306`, database `student_management`
and user `root`. To use the application account above, set its name in the
same PowerShell session before running the app.

```powershell
$env:STUDENT_DB_USER = "student_app"
java -jar .\target\student-management.jar --check
```

In Bash or Zsh, set the user and run the check in the same shell:

```bash
export STUDENT_DB_USER="student_app"
java -jar ./target/student-management.jar --check
```

Enter the MySQL password at the hidden prompt. A successful check prints
the selected database name. The check does not create or modify the database.

```powershell
java -jar .\target\student-management.jar
```

On Linux or macOS, run `java -jar ./target/student-management.jar`.

The app prompts for the password again on each launch. For an IDE without a
terminal console, set `STUDENT_DB_PASSWORD` in the run configuration's
environment variables. Avoid committing passwords or adding them to Java code.
Set `STUDENT_DB_URL` to change the JDBC URL and `STUDENT_DB_USER` to change
the user. Clear a password environment variable after use with
`Remove-Item Env:STUDENT_DB_PASSWORD`.

In Bash or Zsh, set the optional password with
`export STUDENT_DB_PASSWORD="..."` and clear it with
`unset STUDENT_DB_PASSWORD`.

If the project is open in Eclipse, import it as an Existing Maven Project,
select a JDK 17 or newer, then run
[Main.java](src/main/java/com/jspider/students/Main.java) as a Java application.
Configure the environment variables in the run configuration when the IDE
cannot show the password prompt.

### 4. Existing databases

Back up existing data before upgrading. Normal startup checks the table and
reports if a supported older layout needs an upgrade. After reviewing the
backup and permissions, run

```powershell
java -jar .\target\student-management.jar --upgrade
```

On Linux or macOS, use
`java -jar ./target/student-management.jar --upgrade`.

This command can alter the table and requires ALTER permission. Older
ID-based records retain their IDs and have blank roll numbers or marks until
you fill them in. The older roll-number layout receives stable IDs. Duplicate
values can prevent an upgrade. Review conflicts before retrying.

```sql
USE student_management;
SELECT LOWER(email), COUNT(*) FROM students
WHERE email IS NOT NULL GROUP BY LOWER(email) HAVING COUNT(*) > 1;
-- Run this query if the rollno column exists.
SELECT rollno, COUNT(*) FROM students
WHERE rollno IS NOT NULL GROUP BY rollno HAVING COUNT(*) > 1;
```

## How the application works

1. Main selects MySQL or memory storage. MySQL startup checks the table.
2. StudentConsole displays the menu. ConsoleInput reads and validates input.
3. StudentService coordinates operations and checks lookups and duplicates.
4. The StudentRepository interface lets the service use either storage option.
5. JdbcStudentRepository binds user values with PreparedStatement and reads
   rows with ResultSet. JDBC resources close after each operation.
6. The console displays the result or reports a validation or database error.

See [ARCHITECTURE.md](ARCHITECTURE.md) for the diagram and OOP examples.
See [AUDIT_REPORT.md](AUDIT_REPORT.md) for the latest fixes and verification results.

### Menu

| Choice | Action |
| --- | --- |
| 1 | Add one student. |
| 2 | View all students. |
| 3 | Find a student by ID or roll number. |
| 4 | Update selected fields or cancel. |
| 5 | Review and confirm deletion. |
| 6 | Search by name. |
| 7 | Show course rosters and counts. |
| 8 | Add multiple students. Each completed record is saved separately. |
| 9 | Find by roll number. |
| 10 | Find by email. |
| 11 | Show the total student count. |
| 0 | Exit. |

For choices 3, 4 and 5, enter `R42` for roll number 42 or `42` for database
ID 42. During an edit, press Enter to keep a value. Fill in missing legacy
fields when prompted.

## Source and method guide

Each Java file includes class-level Javadoc with `@author` and `@see` tags.
Methods and constructors document their purpose and, where applicable,
`@param`, `@return` and `@throws`. The author tag identifies Himanshu Raj.

Paths below are relative to `src/main/java/com/jspider/students` unless noted.

| File | Purpose and main methods |
| --- | --- |
| [Main.java](src/main/java/com/jspider/students/Main.java) | `main` selects the mode; `checkConnection` verifies the database. |
| [DatabaseConfig.java](src/main/java/com/jspider/students/config/DatabaseConfig.java) | `mysql` configures the data source; `readPassword` obtains the password. |
| [DatabaseInitializer.java](src/main/java/com/jspider/students/config/DatabaseInitializer.java) | `initialize`, `upgrade`, `prepareTable`, `uniqueColumns` and `tableDefinition` inspect and prepare the table. |
| [ConsoleInput.java](src/main/java/com/jspider/students/console/ConsoleInput.java) | `prompt`, `selectStudent`, `details`, `edit` and input helpers read and validate entries. |
| [StudentConsole.java](src/main/java/com/jspider/students/console/StudentConsole.java) | `run` dispatches menu actions; the remaining methods add, select, update, delete and display students. |
| [Person.java](src/main/java/com/jspider/students/model/Person.java) | Holds the name and email and declares `displayLabel`. |
| [Student.java](src/main/java/com/jspider/students/model/Student.java) | Stores student fields; `fromStorage` restores rows and `detailsForUpdate` validates writes. |
| [StudentDetails.java](src/main/java/com/jspider/students/model/StudentDetails.java) | Validates new details with `requireRollNumber` and `requireMarks`. |
| [StudentField.java](src/main/java/com/jspider/students/model/StudentField.java) | Defines text fields and implements `validate` and `label`. |
| [StudentRepository.java](src/main/java/com/jspider/students/repository/StudentRepository.java) | Declares add, lookup, list, count, update and delete operations. |
| [JdbcStudentRepository.java](src/main/java/com/jspider/students/repository/JdbcStudentRepository.java) | Implements storage with JDBC, including `findOne`, `bindDetails` and `readStudent`. |
| [InMemoryStudentRepository.java](src/main/java/com/jspider/students/repository/InMemoryStudentRepository.java) | Implements session storage and checks uniqueness with `checkUnique`. |
| [StudentService.java](src/main/java/com/jspider/students/service/StudentService.java) | Coordinates CRUD, lookups, availability checks, name search and course grouping. |
| [ValidationException.java](src/main/java/com/jspider/students/exception/ValidationException.java) | Reports invalid input. |
| [StudentNotFoundException.java](src/main/java/com/jspider/students/exception/StudentNotFoundException.java) | Reports a missing student. |
| [DataAccessException.java](src/main/java/com/jspider/students/exception/DataAccessException.java) | Wraps a JDBC failure and retains its cause. |

The test files live under `src/test/java/com/jspider/students`.

| Test file | Coverage |
| --- | --- |
| [StudentManagementTest.java](src/test/java/com/jspider/students/StudentManagementTest.java) | H2-backed JDBC tests, scripted console input, duplicate checks and error handling. |
| [StudentServiceTest.java](src/test/java/com/jspider/students/StudentServiceTest.java) | In-memory service behavior, validation, sorting and duplicate checks. |

### Generate HTML API documentation

After building, PowerShell can generate Javadoc for public and private methods.
The following command derives the connector classpath from `pom.xml`, so it
does not pin a connector version in the documentation.

```powershell
$files = Get-ChildItem .\src\main\java -Recurse -Filter *.java | ForEach-Object FullName
mvn -q dependency:build-classpath -Dmdep.outputAbsoluteArtifactFilename=true -Dmdep.outputFile=target/classpath.txt
$classpath = Get-Content .\target\classpath.txt -Raw
& "$env:JAVA_HOME\bin\javadoc.exe" -private --release 17 -encoding UTF-8 -classpath $classpath -d .\target\apidocs @files
```

Open `target/apidocs/index.html`. To change the collective author attribution,
edit the `@author` tags in the source files.

## Tests and troubleshooting

Run `mvn test` to run the JUnit suite. JDBC tests use isolated H2 databases in
MySQL compatibility mode. They do not change your MySQL records.

- **Communications link failure** usually means the server is stopped or the
  host or port is wrong. Check the MySQL service and JDBC URL.
- **Access denied** means the account or password is incorrect or lacks the
  required privileges. Verify the account in MySQL Workbench.
- **Unknown database** means the database does not exist for a read-only
  connection check. Create it using the setup SQL above.
- **Password prompt unavailable** means the process has no terminal console.
  Set the password in the IDE's environment configuration.
- **Table needs an upgrade** means you should back up the database and review
  the `--upgrade` instructions above.
