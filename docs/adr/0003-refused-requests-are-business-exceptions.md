# 3. Refused requests are business exceptions answered in one place

## Context

Every controller method built its own `{"error": "..."}` answers with a hard-coded status. The same message and
status were written in several controllers (for example "Exercice introuvable" in three), and a use case could not
say "refused" without knowing HTTP.

## Decision

The use cases throw `InvalidInputException` (400), `NotFoundException` (404), `ConflictException` (409) or
`UnprocessableException` (422) with the message for the caller. `ApiExceptionHandler` is the only class that
turns them into `{"error": message}` and a status. The messages and the order of the checks are the ones of the
first version of the API, pinned by the API tests.

## Alternatives rejected

- **Return a result object from each use case** (success or failure). Explicit, but every call site would have to
  translate it, which is the duplication we are removing.
- **Let the controllers keep their own error answers.** The messages would stay duplicated.

## Consequences

Checking the body of a request is still a job of the controller (is `studentId` present?). A request with a wrong
JSON type still ends in a 500, as before: it is outside the contract of the API and not part of this exercise.
