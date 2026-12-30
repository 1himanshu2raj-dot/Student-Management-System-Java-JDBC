# Project audit

## Scope

Reviewed the Java source and tests, Maven build, SQL schema, README and
architecture guide. Eclipse workspace metadata and generated build files are
not application source and were left alone.

## Changes

- Fixed schema inspection to require a single-column unique index for the
  student ID, roll number and email. A composite key alone does not establish
  uniqueness for one column.
- Validated complete student details before repository updates. Incomplete
  legacy records now produce a validation error instead of a null unboxing
  error in the in-memory repository.
- Made in-memory lookups tolerate missing legacy roll numbers and emails.
- Corrected the architecture guide's constructor description.
- Added class, field, constructor and method Javadoc throughout the Java
  source and tests. Class comments include `@author` and `@see`. Method comments
  describe parameters, return values and declared exceptions where applicable.
- Expanded the README with installation, MySQL setup, application flow,
  source-file descriptions, API documentation instructions and troubleshooting.

## Verification

- A clean Maven package build passed with 27 JUnit tests.
- Java compilation with private Javadoc checks and warnings treated as errors
  passed for production and test sources.
- An isolated MySQL 8.4 instance passed connection, CRUD, persistence, legacy
  upgrade and duplicate-conflict checks. A composite-key schema was rejected
  without changing its table.
- Port 3306 on the user's machine was unreachable during the audit. The
  credentials for the user's live database could not be verified. Start the
  MySQL service and run the README's `--check` command to verify that connection.

## Build output

The executable JAR is at `target/student-management.jar`. See
[README.md](README.md) for local setup and [ARCHITECTURE.md](ARCHITECTURE.md)
for the package diagram.
