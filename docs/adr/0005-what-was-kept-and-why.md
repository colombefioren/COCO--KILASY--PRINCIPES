# 5. What was kept as it is, and why

## Decisions

- **A mail outage still answers 500 while the grade is saved.** The email notifier is "critical" (`isCritical()`),
  the SMS is not. This is the behavior of the clean version we started from, it is pinned by
  `GradeSubmissionApiTest`, and changing it is a product decision (should the teacher be told that the grade is
  saved but the student not notified?), not a refactoring. The grade is saved before the notification, so it is
  never lost.
- **The request bodies are still `Map<String, Object>`.** Typing them is the subject of the clean code lessons, not of
  the design principles of this exercise, and it would not change a dependency arrow. A wrong JSON type is still a 500.
- **`Exercise` is serialized directly by `GET /exercises`.** The public JSON follows the names of the domain record.
  A dedicated response type would decouple them, but there is only one client so far and the golden master pins the
  shape. Revisit it the day the domain needs a name that the API must not change.
- **No `web` package and no hexagonal naming.** The controllers stay in `hei.school`: moving them would rename a package
  and change imports, but no dependency. The architecture of the next chapter can decide.
- **The CSV prints the submission date through `java.sql.Timestamp`.** It reproduces the text of the first version
  (`2026-11-09 18:00:00.0`) that the registrar's Excel macros read.

## Consequences

These are the known open points of this design. Each one is a decision that can change with a new requirement, and
the tests say what changes.
