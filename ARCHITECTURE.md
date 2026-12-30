# JSPider Student Management System architecture

[Main](src/main/java/com/jspider/students/Main.java) selects a repository.
The console calls the service, which uses the repository interface. The default
repository uses JDBC and MySQL. Memory mode uses a Java map.

```mermaid
flowchart TD
    U[User] --> C[StudentConsole]
    C --> I[ConsoleInput]
    I --> S[StudentService]
    C --> S
    S --> R[StudentRepository]
    R --> J[JdbcStudentRepository]
    R --> M[InMemoryStudentRepository]
    J -->|PreparedStatement and ResultSet| DB[(MySQL)]
    M --> L[LinkedHashMap keyed by ID]
    Main --> B[DatabaseInitializer]
    B --> DB
```

## Packages

| Package | Responsibility |
| --- | --- |
| [console](src/main/java/com/jspider/students/console) | Menu, prompts, edit selection and confirmation |
| [model](src/main/java/com/jspider/students/model) | Person, Student, validated StudentDetails and StudentField |
| [service](src/main/java/com/jspider/students/service) | CRUD, lookup, uniqueness checks, counts and course grouping |
| [repository](src/main/java/com/jspider/students/repository) | Storage interface and JDBC and memory implementations |
| [config](src/main/java/com/jspider/students/config) | MySQL credentials and table initialization and upgrades |
| [exception](src/main/java/com/jspider/students/exception) | Validation, missing student and database exceptions |

## Object-oriented programming

| Concept | Example |
| --- | --- |
| Encapsulation | Person and Student keep fields private and final. Validated StudentDetails supplies new values for an update. |
| Inheritance | Student extends the abstract Person class and inherits name and email accessors. |
| Abstraction | Person declares displayLabel. StudentRepository defines storage operations without exposing SQL. |
| Polymorphism | StudentService calls the StudentRepository interface. Java dispatches to the JDBC or memory implementation. A Person reference can also call Student.displayLabel. |
| Overriding | Student implements displayLabel and overrides equals and hashCode. Both repositories implement the interface methods. |
| Overloading | Student has a public constructor for validated details and a private constructor for stored fields. |
| Composition | The console holds a service and the service holds a repository. Main supplies the chosen implementation. |

## Collections and Java features

JDBC builds an ArrayList from the result set and returns a list snapshot.
Memory storage uses LinkedHashMap for lookup by ID. The course roster uses a
case-insensitive TreeMap and TreeSet for sorted courses and student IDs.
Streams, lambdas and method references filter and sort name searches and group
courses. Generics let the input reader reuse its retry loop. Records, enums,
Optional, text blocks and switch expressions are used throughout the app.

## Updates and validation

The user can select a database ID or prefix a roll number with R. The console
shows the selected student and prompts for the requested fields. The service
passes validated details to the repository. JDBC binds the values and the
stable ID in a prepared statement.

```sql
UPDATE students SET rollno = ?, name = ?, email = ?, course = ?, marks = ?
WHERE id = ?
```

Unique constraints protect roll numbers and emails during concurrent writes.
The service also checks availability during entry so the user can retry a
single field. Existing records may have missing fields until the user fills
them in.

## Exceptions and database setup

ValidationException triggers another prompt or returns to the menu.
StudentNotFoundException reports an unknown ID, roll number or email.
DataAccessException retains the underlying SQLException. JDBC resources are
closed with try-with-resources. Startup checks the table and creates it if
missing. The `--upgrade` command upgrades known layouts after a backup.
If duplicate data prevents an upgrade, the app stops for review.
See [README.md](README.md) for setup and recovery instructions.

The [service tests](src/test/java/com/jspider/students/StudentServiceTest.java)
exercise memory storage. The [JDBC and console tests](src/test/java/com/jspider/students/StudentManagementTest.java)
use isolated H2 databases.
