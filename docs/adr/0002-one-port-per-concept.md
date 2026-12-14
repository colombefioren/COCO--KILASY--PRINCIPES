# 2. One port per concept, and how far to split

## Context

`ExerciseRepository` held two different things: the exercises (`findAll`, `findById`, `create`) and the moment a
student started the countdown of a timed exercise (`findStart`, `start`). Four of its clients (`GradeSubmission`,
`ViewSubmission`, `ExportGrades`, `CreateExercise`) never used the timer.

## Decision

Split it in two ports: `ExerciseRepository` and `ExerciseStartRepository`, each with its own JDBC adapter and its
own table. The clients that need both (`StartExercise`, `SubmitExercise`, `ViewTranscript`) receive both.

## Alternatives rejected

- **Keep one interface.** Four clients depended on methods they do not use, and a test double of the exercises had
  to implement the timer.
- **One interface per method.** `findAll`, `findById` and `create` are always wanted by different clients, but a
  one-method interface for each would multiply the files without a client that needs them separately: the question
  "does this abstraction answer a real need?" gets the answer no.
- **Split `SubmissionRepository`.** Its five methods (`existsFor`, `save`, `findById`, `findByStudent`, `findAll`,
  `saveGrade`) are all about the same table and the same reason to change. Nobody uses only one half of them.

## Consequences

The port stays small and each adapter owns one table. If a third group of methods shows up for an observed reason
(for example a statistics query used by a single client), it gets its own port then.
