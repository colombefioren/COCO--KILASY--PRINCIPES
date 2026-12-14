# 5. What was kept, what changed on purpose, and what stays open

## Changed on purpose

The refactoring keeps the behavior of the first version, pinned by the API tests and the golden master, with these
deliberate exceptions. Each has its own commit and its own tests.

- **A wrong JSON type, a missing body or invalid JSON answers 400** with `{"error": ...}`. The first version failed
  with a 500 (a cast error in the controller). Typed request records make it a refusal of the caller.
- **A unique-constraint violation answers 409.** Two concurrent requests can pass the "already submitted?" check; the
  database refuses the second insert, and that refusal is now the same business answer as the check, not a 500. The
  same holds for a second concurrent start of a countdown.
- **The grading moment comes from the injected `Clock`**, not from the database `now()`. The column is never read.

## Kept as it is, and why

- **A mail outage still answers 500 while the grade is saved.** The email notifier is "critical" (`isCritical()`),
  the SMS is not. This is the behavior of the clean version we started from, it is pinned by
  `GradeSubmissionApiTest`, and changing it is a product decision (should the teacher be told that the grade is
  saved but the student not notified?), not a refactoring. The grade is saved before the notification, so it is
  never lost.
- **No transaction around "save the grade, then notify".** The notification must happen after the grade is
  durable, and a failing channel must not undo it. A transaction would hold the connection while a mail server
  answers.
- **The CSV prints the submission date through `java.sql.Timestamp`.** It reproduces the text of the first version
  (`2026-11-09 18:00:00.0`) that the registrar's Excel macros read. A comment in `GradesCsv` says so.
- **The application layer still imports the `@Service` annotation of Spring.** It is a label, not a dependency on a
  technical detail. Wiring the beans elsewhere would add a configuration class for no gain today.
- **The default teacher is still `1`.** There is no authentication yet, and the TODO says what to do once there is.

## Open

- **The clock of the database and of the application can differ** for the creation dates written by the schema
  defaults (`created_at`, `started_at DEFAULT now()`). Nothing reads them yet.
- **`ViewTranscript` reads all the exercises and all the submissions of a student**, then joins them in memory. It is
  three queries for any number of exercises. A student with thousands of exercises would need a paged read.
- **No authentication and no authorization**: the student or teacher id comes in the body, as in the first version.
