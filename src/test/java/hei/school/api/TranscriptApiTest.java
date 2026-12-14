package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** GET /students and GET /students/{id}/transcript */
class TranscriptApiTest extends ApiTest {

    private static final long ALICE = 1;
    private static final long BOB = 2;
    private static final long CLARA = 3;
    private static final long EMMA = 5;
    private static final long FELIX = 6;

    private Map<String, Object> line(Response transcript, String exercise) {
        List<Map<String, Object>> lines = transcript.json("$.exercises[?(@.exercise == '" + exercise + "')]");
        assertThat(lines).as("transcript lines of " + exercise).hasSize(1);
        return lines.get(0);
    }

    @Test
    void theStudentListHoldsTheSixDemoStudentsOrderedByName() {
        Response answer = get("/students");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<List<String>>json("$[*].full_name"))
                .containsExactly("Alice", "Bob", "Clara", "David", "Emma", "Felix");
        assertThat(answer.<String>json("$[0].reference")).isEqualTo("STD24001");
        assertThat(answer.<String>json("$[0].email")).isEqualTo("alice@etu.kilasy.test");
        assertThat(answer.<String>json("$[0].phone")).isEqualTo("+261 34 00 000 01");
        assertThat(answer.<String>json("$[0].cohort")).isEqualTo("L3-A");
    }

    @Test
    void anUnknownStudentHasNoTranscript() {
        Response answer = get("/students/999/transcript");

        assertThat(answer.status()).isEqualTo(404);
        assertThat(answer.error()).isEqualTo("Étudiant introuvable");
    }

    @Test
    void theTranscriptStartsWithTheIdentityOfTheStudent() {
        Response answer = get("/students/" + ALICE + "/transcript");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<String>json("$.reference")).isEqualTo("STD24001");
        assertThat(answer.<String>json("$.student")).isEqualTo("Alice");
        assertThat(answer.<String>json("$.email")).isEqualTo("alice@etu.kilasy.test");
        assertThat(answer.<String>json("$.cohort")).isEqualTo("L3-A");
    }

    @Test
    void theExercisesAreOrderedByDeadline() {
        Response answer = get("/students/" + ALICE + "/transcript");

        assertThat(answer.<List<String>>json("$.exercises[0:3].exercise"))
                .containsExactly("Tri à bulles", "Pile et file", "Requêtes SQL avec jointures");
    }

    @Test
    void aGradedExerciseShowsItsGradeFeedbackAndSubmissionDate() {
        Map<String, Object> line = line(get("/students/" + ALICE + "/transcript"), "Tri à bulles");

        assertThat(line.get("status")).isEqualTo("CORRIGÉ");
        assertThat(line.get("deadline")).isEqualTo("2026-11-10");
        assertThat(line.get("submittedAt")).isEqualTo("2026-11-09T18:00:00");
        assertThat(line.get("late")).isEqualTo(false);
        assertThat(((Number) line.get("grade")).doubleValue()).isEqualTo(16.0);
        assertThat(line.get("feedback")).isEqualTo("Correct, pense à arrêter la boucle quand le tableau est trié.");
    }

    @Test
    void aLateExerciseShowsTheGradeAfterThePenalty() {
        Map<String, Object> line = line(get("/students/" + BOB + "/transcript"), "Tri à bulles");

        assertThat(line.get("late")).isEqualTo(true);
        assertThat(((Number) line.get("grade")).doubleValue()).isEqualTo(14.4);
    }

    @Test
    void aSubmissionWaitingForCorrectionHasNoGrade() {
        Map<String, Object> line = line(get("/students/" + BOB + "/transcript"), "Pile et file");

        assertThat(line.get("status")).isEqualTo("EN ATTENTE DE CORRECTION");
        assertThat(line.get("grade")).isNull();
        assertThat(line.get("late")).isEqualTo(true);
        assertThat(line).doesNotContainKey("feedback");
    }

    @Test
    void anExercisePastItsDeadlineAndNeverSubmittedIsMarkedNotHandedIn() {
        Map<String, Object> line = line(get("/students/" + CLARA + "/transcript"), "Requêtes SQL avec jointures");

        assertThat(line.get("status")).isEqualTo("NON RENDU");
        assertThat(line.get("grade")).isNull();
        assertThat(line).doesNotContainKey("submittedAt").doesNotContainKey("late");
    }

    @Test
    void anExerciseStillOpenAndNeverSubmittedIsMarkedToHandIn() {
        jdbc.update("INSERT INTO exercise (teacher_id, title, max_points, deadline) VALUES (1, 'Encore ouvert', 20, ?)",
                java.sql.Date.valueOf(LocalDate.now().plusDays(1)));

        Map<String, Object> line = line(get("/students/" + CLARA + "/transcript"), "Encore ouvert");

        assertThat(line.get("status")).isEqualTo("À RENDRE");
        assertThat(line.get("grade")).isNull();
    }

    @Test
    void theAverageIsTheMeanOfTheGradedExercises() {
        // Alice: 16 + 17 + 16.5 out of three graded exercises
        Response answer = get("/students/" + ALICE + "/transcript");

        assertThat(answer.<Double>json("$.average")).isEqualTo(16.5);
    }

    @Test
    void theAverageIsRoundedHalfUpToTwoDecimals() {
        // Alice's SQL queries submission (id 9) becomes 32.1 out of 40, so 16.1 once rounded:
        // (16 + 17 + 16.1) / 3 = 16.3666...
        jdbc.update("UPDATE submission SET raw_points = 32.1 WHERE id = 9");

        Response answer = get("/students/" + ALICE + "/transcript");

        assertThat(answer.<Double>json("$.average")).isEqualTo(16.37);
    }

    @Test
    void theAverageIsTheMeanOfTheGradesAfterPenaltyAndRounding() {
        // Emma: only the SQL queries exercise is graded, 27.5 out of 40, which is 13.8 once rounded
        Response answer = get("/students/" + EMMA + "/transcript");

        assertThat(answer.<Double>json("$.average")).isEqualTo(13.8);
    }

    @Test
    void theAverageIsEmptyWhenNothingIsGradedYet() {
        Response answer = get("/students/" + FELIX + "/transcript");

        assertThat(answer.has("$.average")).isTrue();
        assertThat(answer.<Object>json("$.average")).isNull();
    }

    @Test
    void aTimedExerciseShowsItsDurationAndTheTimeUsed() {
        long timed = insertExercise("Minuté", 20, null, 60);
        jdbc.update("INSERT INTO exercise_start (exercise_id, student_id, started_at) VALUES (?, ?, ?)",
                timed, ALICE, Timestamp.valueOf(LocalDateTime.of(2026, 12, 1, 10, 0)));
        jdbc.update("INSERT INTO submission (exercise_id, student_id, content, submitted_at) VALUES (?, ?, 'code', ?)",
                timed, ALICE, Timestamp.valueOf(LocalDateTime.of(2026, 12, 1, 10, 25)));

        Map<String, Object> line = line(get("/students/" + ALICE + "/transcript"), "Minuté");

        assertThat(line).containsKey("deadline");
        assertThat(line.get("deadline")).isNull();
        assertThat(line.get("durationMinutes")).isEqualTo(60);
        assertThat(line.get("timeUsedMinutes")).isEqualTo(25);
        assertThat(line.get("status")).isEqualTo("EN ATTENTE DE CORRECTION");
    }

    @Test
    void anExerciseWithoutDurationShowsNoDurationNorTimeUsed() {
        Map<String, Object> line = line(get("/students/" + ALICE + "/transcript"), "Tri à bulles");

        assertThat(line).doesNotContainKey("durationMinutes").doesNotContainKey("timeUsedMinutes");
    }
}
