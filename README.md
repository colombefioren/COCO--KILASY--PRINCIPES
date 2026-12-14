# Kilasy

Kilasy is a programming exercise platform. Teachers publish exercises with a deadline, students submit their code or a link to their GitHub repository, and teachers then grade them. Students receive their grade by email.

Production version: 1.3.0.

## Stack

- Java 21, Spring Boot 4 (Web MVC, JDBC, Mail)
- PostgreSQL 17
- Maven

## Getting started

Pre-requisites: JDK 21, Maven and Docker (see the installation guide on hei-lms.app).

```bash
docker compose up -d
mvn spring-boot:run
```

The API responds on http://localhost:8080.

`docker compose` starts two services:

- PostgreSQL on port 5432;
- Mailpit, a fake mail server: emails sent by Kilasy are displayed at http://localhost:8025.

**The SQL scripts are idempotent**: at every startup the schema and the demo data are created only if missing, and existing data is kept. To start from scratch, run `docker compose down` (PostgreSQL has no persistent volume, so removing the container wipes the data). The demo data is: 2 teachers, 6 students, 5 exercises and 12 submissions.

## Design

The code is split in three layers. **The arrows point to the business**: the web layer and the infrastructure know
the application, the application knows the domain, the domain knows nothing. `DependencyDirectionTest` reads the
imports of the sources and fails if an arrow points the wrong way.

| Layer | Package | What lives here | May import |
| --- | --- | --- | --- |
| Web | `hei.school.web` | controllers, the request and response records (no map is left), the exception handler, the CSV format | application, domain |
| Application | `hei.school.application` | one use case per action of a user, and the **ports** it needs (`StudentRepository`, `SubmissionRepository`, `ExerciseRepository`, `ExerciseStartRepository`, `GradeNotifier`) | domain, Java, `@Service` |
| Domain | `hei.school.domain` | `Exercise`, `Student`, `Submission`, `SubmissionWindow`, `GradeRules`: the rules, in pure Java | Java only |
| Infrastructure | `hei.school.infrastructure` | the adapters: JDBC repositories, the email and the simulated SMS | application, domain |

The ports belong to the application and speak its vocabulary. The adapters implement them. This is the inversion of
dependencies: JDBC and the mail server depend on the business, the business does not depend on them. The SQL, and so
every column name, lives in the four JDBC repositories only.

Everything is injected through constructors into `final` fields, and the objects that cross a layer are immutable
records.

Use cases: `CreateExercise`, `StartExercise`, `SubmitExercise`, `GradeSubmission`, `ViewSubmission`,
`ViewTranscript`, `ExportGrades`. A refused request is a business exception (`InvalidInputException`,
`NotFoundException`, `ConflictException`, `UnprocessableException`) answered by `ApiExceptionHandler`, which also answers 400 for an unreadable body or a wrong
JSON type. A port says "not found" once (`getById`), not each use case. Time comes from
an injected `Clock`.

The design decisions and the alternatives rejected are in [`docs/adr`](docs/adr).

### Adding a notification channel

Write one class in `hei.school.infrastructure` that implements `GradeNotifier` and is a Spring `@Component`.
Nothing else changes. Override `isCritical()` only if the failure of this channel must fail the request.

### Where a change goes

| Change | Where |
| --- | --- |
| the late penalty, the rounding | `GradeRules` |
| what "late" means, the time limit of an exercise | `SubmissionWindow` |
| a rule of a user action (who can submit, what a submission needs) | the use case of that action |
| a column name, an SQL query | the JDBC repository of that table |
| the text of an error, a status code | the use case, `ApiExceptionHandler` |
| the registrar's CSV format | `GradesCsv` |
| the shape of the transcript JSON | `TranscriptJson` |

## Tests

```bash
mvn test
```

Docker must be running: the API tests start a throwaway PostgreSQL 17 with Testcontainers (no need for `compose.yaml`).

- **Unit tests of the use cases** (`hei.school.application`): in-memory ports and a fixed clock, no Spring, no
  database. The whole suite of a use case runs in about 0.1 s.
- **Unit tests of the rules** (`hei.school.domain`): `GradeRules`, `SubmissionWindow`.
- **API tests** (`hei.school.api`): the whole application on a real PostgreSQL, called over HTTP. They pin the
  behavior of every endpoint (status codes, messages, grades, CSV).
- **Golden master** (`src/test/resources/golden-master`): the answers of the read endpoints on the demo data, recorded
  once from the code before the refactoring. See its README: the files are never regenerated.
- **`DependencyDirectionTest`**: the layers.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/exercises` | List exercises |
| GET | `/exercises/{id}` | Exercise details |
| POST | `/exercises` | Create an exercise (teacher) |
| POST | `/exercises/{id}/start` | Start the countdown of a timed exercise (student) |
| POST | `/exercises/{id}/submissions` | Submit an exercise (student) |
| GET | `/submissions/{id}` | Submission details |
| PUT | `/submissions/{id}/grade` | Grade a submission (teacher) |
| GET | `/students` | List students |
| GET | `/students/{id}/transcript` | A student's grade transcript |
| GET | `/exports/grades.csv` | Grades export for the registrar's office |

There is no authentication yet: the student or teacher identifier is passed in the request body.

## Examples

Create an exercise:

```bash
curl -X POST http://localhost:8080/exercises \
  -H "Content-Type: application/json" \
  -d '{"title": "Recherche dichotomique", "maxPoints": 20, "deadline": "2027-03-01", "teacherId": 1}'
```

Submit an exercise:

```bash
curl -X POST http://localhost:8080/exercises/4/submissions \
  -H "Content-Type: application/json" \
  -d '{"studentId": 2, "repoUrl": "https://github.com/bob/reservation-api"}'
```

Grade a submission, then check the email received at http://localhost:8025:

```bash
curl -X PUT http://localhost:8080/submissions/5/grade \
  -H "Content-Type: application/json" \
  -d '{"points": 15, "feedback": "Bien, mais commente ton code."}'
```

View a grade transcript and the export:

```bash
curl http://localhost:8080/students/1/transcript
curl http://localhost:8080/exports/grades.csv
```

## Business rules

- A submission contains code, a link to a GitHub repository, or both.
- A student can only submit once per exercise.
- A submission sent after the deadline day is marked as late.
- Points are entered on the exercise's scale (10, 20, 40…) and converted to a grade out of 20.
