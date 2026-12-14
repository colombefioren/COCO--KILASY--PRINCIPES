# 4. Time is an injected dependency

## Context

"Is it late?", "is the deadline in the future?" and "is the time of a timed exercise over?" all depend on now.
`LocalDateTime.now()` was written in the code, so a test could only run on the real date and would start to fail
the day an exercise of the demo data passed its deadline.

## Decision

The use cases receive a `java.time.Clock`. The application provides the system clock (`ClockConfiguration`), a test
provides a fixed one. The grading moment is also taken from the clock instead of the database `now()`.

## Alternatives rejected

- **Keep `now()` and write tests around the real date.** Tests that depend on the calendar fail without any code
  change.
- **A home-made `TimeProvider` interface.** `Clock` is already the standard abstraction of the JDK.

## Consequences

The boundaries (a deadline today, a time limit reached to the minute) are tested exactly in
`CreateExerciseTest`, `SubmitExerciseTest` and `ViewTranscriptTest`.
