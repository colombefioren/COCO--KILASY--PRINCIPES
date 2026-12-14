# 1. Dependencies point to the business

## Context

The controllers of the starting point ran SQL through `JdbcTemplate`, mixed validation, business rules, persistence
and HTTP in the same method, and read the same column names (`raw_points`, `max_points`, `deadline`...) as text in
several classes. A column rename compiled and failed at run time in three places. A rule could not be tested without
a database, and a use case could not be read without understanding SQL.

## Decision

- The business owns the abstractions. The application layer defines ports (`StudentRepository`,
  `SubmissionRepository`, `ExerciseRepository`, `ExerciseStartRepository`) in its own vocabulary.
- The JDBC adapters in `infrastructure` implement them. They are the only classes that know a table or a column.
- One use class per action of a user (`SubmitExercise`, `GradeSubmission`...). A controller reads the request, calls
  one use case and writes the answer.
- The rules about a quantity live with the quantity: `Submission` knows whether it is late and its penalized grade,
  `SubmissionWindow` knows its time limits.
- `DependencyDirectionTest` fails if the domain imports anything but Java, if the application imports JDBC or the
  mail library, or if the web layer imports the infrastructure.

## Alternatives rejected

- **Keep the SQL in the controllers and only extract the rules.** Cheaper, but the hidden dependency on the column
  names stays, and the use cases cannot be tested without a database.
- **One repository interface for the whole database.** One file instead of four, but every client would depend on
  every method, and any change would touch the interface they all use.
- **Put the use cases and the entities in the web layer.** Fewer files, but then the business depends on the
  framework.

## Consequences

- More files and more lines to write: the production code went from 16 files and 893 lines to 38 files and 1,462
  lines. This is the price of the change cost. Renaming
  `raw_points` now touches 1 class instead of 3, `max_points` 1 instead of 4, `duration_minutes` 1 instead of 4.
- The use cases are tested in milliseconds with in-memory ports and a fixed clock.
- The application layer still imports the `@Service` annotation of Spring. It is a label, not a dependency on a
  technical detail such as the database or the mail server, and wiring the beans elsewhere would add a
  configuration class for no gain today.
