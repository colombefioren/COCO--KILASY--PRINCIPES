package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** POST /exercises/{id}/start */
class StartExerciseApiTest extends ApiTest {

    private static final long ALICE = 1;
    private static final long BOB = 2;
    private static final long NOT_TIMED_EXERCISE = 4;

    private Response start(long exercise, String jsonBody) {
        return post("/exercises/" + exercise + "/start", jsonBody);
    }

    @Test
    void theStudentIdIsRequired() {
        long timed = insertExercise("Minuté", 20, null, 90);

        Response answer = start(timed, "{}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("studentId est obligatoire");
    }

    @Test
    void anUnknownExerciseIsNotFound() {
        Response answer = start(999, "{\"studentId\": " + ALICE + "}");

        assertThat(answer.status()).isEqualTo(404);
        assertThat(answer.error()).isEqualTo("Exercice introuvable");
    }

    @Test
    void anExerciseWithoutDurationCannotBeStarted() {
        Response answer = start(NOT_TIMED_EXERCISE, "{\"studentId\": " + ALICE + "}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Cet exercice n'est pas minuté");
    }

    @Test
    void anUnknownStudentIsNotFound() {
        long timed = insertExercise("Minuté", 20, null, 90);

        Response answer = start(timed, "{\"studentId\": 999}");

        assertThat(answer.status()).isEqualTo(404);
        assertThat(answer.error()).isEqualTo("Étudiant introuvable");
    }

    @Test
    void theExerciseIsCheckedBeforeTheStudent() {
        Response answer = start(NOT_TIMED_EXERCISE, "{\"studentId\": 999}");

        assertThat(answer.error()).isEqualTo("Cet exercice n'est pas minuté");
    }

    @Test
    void startingAnExerciseRecordsTheStartAndAnnouncesTheEnd() {
        long timed = insertExercise("Minuté", 20, null, 90);

        Response answer = start(timed, "{\"studentId\": " + ALICE + "}");

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.<Integer>json("$.exerciseId")).isEqualTo((int) timed);
        assertThat(answer.<Integer>json("$.studentId")).isEqualTo((int) ALICE);
        assertThat(answer.<Integer>json("$.durationMinutes")).isEqualTo(90);
        LocalDateTime startedAt = LocalDateTime.parse(answer.<String>json("$.startedAt"));
        LocalDateTime endsAt = LocalDateTime.parse(answer.<String>json("$.endsAt"));
        assertThat(Duration.between(startedAt, endsAt)).isEqualTo(Duration.ofMinutes(90));
        assertThat(Duration.between(startedAt, LocalDateTime.now())).isLessThan(Duration.ofMinutes(1));
        assertThat(startCount(timed, ALICE)).isEqualTo(1);
    }

    @Test
    void startingAgainKeepsTheFirstStartAndAnswers200() {
        long timed = insertExercise("Minuté", 20, null, 90);
        LocalDateTime firstStart = LocalDateTime.of(2026, 12, 1, 10, 0);
        jdbc.update("INSERT INTO exercise_start (exercise_id, student_id, started_at) VALUES (?, ?, ?)",
                timed, ALICE, Timestamp.valueOf(firstStart));

        Response answer = start(timed, "{\"studentId\": " + ALICE + "}");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<String>json("$.startedAt")).isEqualTo("2026-12-01T10:00:00");
        assertThat(answer.<String>json("$.endsAt")).isEqualTo("2026-12-01T11:30:00");
        assertThat(startCount(timed, ALICE)).isEqualTo(1);
    }

    @Test
    void everyStudentHasHisOwnCountdown() {
        long timed = insertExercise("Minuté", 20, null, 90);

        start(timed, "{\"studentId\": " + ALICE + "}");
        Response bob = start(timed, "{\"studentId\": " + BOB + "}");

        assertThat(bob.status()).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM exercise_start WHERE exercise_id = ?", Integer.class, timed))
                .isEqualTo(2);
    }

    @Test
    void anExerciseWithBothADeadlineAndADurationCanBeStarted() {
        long timed = insertExercise("Minuté", 20, LocalDateTime.now().toLocalDate().plusDays(3), 45);

        Response answer = start(timed, "{\"studentId\": " + ALICE + "}");

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.<Integer>json("$.durationMinutes")).isEqualTo(45);
    }

    private int startCount(long exercise, long student) {
        return jdbc.queryForObject("SELECT count(*) FROM exercise_start WHERE exercise_id = ? AND student_id = ?",
                Integer.class, exercise, student);
    }
}
