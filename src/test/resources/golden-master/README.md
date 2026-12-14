# Golden master of the read endpoints

These files are the answers of the application to the demo data (`data.sql`), recorded **once**,
before any refactoring, from the code of commit `634a3ce` (the `clean` branch of `hei-ryan/hei-kilasy`).

| File | Endpoint |
| --- | --- |
| `students.json` | `GET /students` |
| `exercises.json` | `GET /exercises` |
| `submission-1.json` to `submission-12.json` | `GET /submissions/{id}` |
| `grades.csv` | `GET /exports/grades.csv` |

They were produced by starting that commit on a fresh PostgreSQL 17 and saving the responses (the JSON
files were then only re-indented, with sorted keys, so that a difference is readable in a diff).

**Never regenerate these files after changing the code.** A reference made from the code under test proves
nothing. If a rule really has to change, change the expected value by hand, in its own commit, and explain it.

The transcripts (`GET /students/{id}/transcript`) are not part of the golden master: the status of an exercise
nobody handed in depends on today's date, so they are pinned by the named tests of `TranscriptApiTest`.
