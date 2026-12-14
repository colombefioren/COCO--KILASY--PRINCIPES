package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** POST /exercises/{id}/submissions */
class SubmitExerciseApiTest extends ApiTest {

    private static final long ALICE = 1;
    private static final long BOB = 2;
    private static final long EMMA = 5;
    private static final long BUBBLE_SORT = 1; // deadline 2026-11-10, always in the past

    @Test
    void theStudentIdIsRequired() {
        Response answer = post("/exercises/" + BUBBLE_SORT + "/submissions", "{\"content\": \"code\"}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("studentId est obligatoire");
    }

    @Test
    void aSubmissionNeedsCodeOrAGithubLink() {
        long exercise = insertOpenExercise();

        Response answer = post("/exercises/" + exercise + "/submissions", "{\"studentId\": " + BOB + "}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Il faut du code ou un lien vers un dépôt GitHub");
    }

    @Test
    void blankCodeAloneCountsAsNoCode() {
        long exercise = insertOpenExercise();

        Response answer = post("/exercises/" + exercise + "/submissions",
                "{\"studentId\": " + BOB + ", \"content\": \"   \"}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Il faut du code ou un lien vers un dépôt GitHub");
    }

    @Test
    void theLinkMustPointToGithub() {
        long exercise = insertOpenExercise();

        Response answer = post("/exercises/" + exercise + "/submissions",
                "{\"studentId\": " + BOB + ", \"repoUrl\": \"https://gitlab.com/bob/api\"}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Le lien doit pointer vers GitHub");
    }

    @Test
    void anUnknownExerciseIsNotFound() {
        Response answer = post("/exercises/999/submissions", "{\"studentId\": " + BOB + ", \"content\": \"code\"}");

        assertThat(answer.status()).isEqualTo(404);
        assertThat(answer.error()).isEqualTo("Exercice introuvable");
    }

    @Test
    void anUnknownStudentIsNotFound() {
        long exercise = insertOpenExercise();

        Response answer = post("/exercises/" + exercise + "/submissions", "{\"studentId\": 999, \"content\": \"code\"}");

        assertThat(answer.status()).isEqualTo(404);
        assertThat(answer.error()).isEqualTo("Étudiant introuvable");
    }

    @Test
    void theExerciseIsLookedUpBeforeTheStudent() {
        Response answer = post("/exercises/999/submissions", "{\"studentId\": 999, \"content\": \"code\"}");

        assertThat(answer.error()).isEqualTo("Exercice introuvable");
    }

    @Test
    void aStudentSubmitsOnlyOncePerExercise() {
        Response answer = post("/exercises/" + BUBBLE_SORT + "/submissions",
                "{\"studentId\": " + ALICE + ", \"content\": \"again\"}");

        assertThat(answer.status()).isEqualTo(409);
        assertThat(answer.error()).isEqualTo("Cet étudiant a déjà soumis cet exercice");
    }

    @Test
    void aSubmissionBeforeTheDeadlineIsSavedAndNotLate() {
        long exercise = insertOpenExercise();

        Response answer = post("/exercises/" + exercise + "/submissions",
                "{\"studentId\": " + BOB + ", \"repoUrl\": \"https://github.com/bob/api\"}");

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.<Boolean>json("$.late")).isFalse();
        assertThat(answer.<String>json("$.message")).isEqualTo("Soumission enregistrée");
        int id = answer.json("$.id");
        assertThat(jdbc.queryForObject("SELECT repo_url FROM submission WHERE id = ?", String.class, id))
                .isEqualTo("https://github.com/bob/api");
    }

    @Test
    void aSubmissionAfterTheDeadlineIsSavedAndMarkedLate() {
        Response answer = post("/exercises/" + BUBBLE_SORT + "/submissions",
                "{\"studentId\": " + EMMA + ", \"content\": \"late code\"}");

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.<Boolean>json("$.late")).isTrue();
        assertThat(answer.<String>json("$.message")).isEqualTo("Soumission enregistrée, mais en retard");
        int id = answer.json("$.id");
        assertThat(jdbc.queryForObject("SELECT content FROM submission WHERE id = ?", String.class, id))
                .isEqualTo("late code");
    }

    @Test
    void codeAndALinkCanBeSentTogether() {
        long exercise = insertOpenExercise();

        Response answer = post("/exercises/" + exercise + "/submissions",
                "{\"studentId\": " + BOB + ", \"content\": \"code\", \"repoUrl\": \"https://github.com/bob/api\"}");

        assertThat(answer.status()).isEqualTo(201);
    }

    @Test
    void aTimedExerciseCannotBeSubmittedBeforeItIsStarted() {
        long exercise = insertExercise("Minuté", 20, null, 60);

        Response answer = post("/exercises/" + exercise + "/submissions", "{\"studentId\": " + BOB + ", \"content\": \"code\"}");

        assertThat(answer.status()).isEqualTo(422);
        assertThat(answer.error()).isEqualTo(
                "Cet exercice est minuté : démarrez-le avec POST /exercises/" + exercise + "/start avant de soumettre");
    }

    @Test
    void aTimedExerciseCanBeSubmittedBeforeTheTimeIsOver() {
        long exercise = insertExercise("Minuté", 20, null, 60);
        startedAt(exercise, BOB, LocalDateTime.now().minusMinutes(10));

        Response answer = post("/exercises/" + exercise + "/submissions", "{\"studentId\": " + BOB + ", \"content\": \"code\"}");

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.<Boolean>json("$.late")).isFalse();
    }

    @Test
    void aTimedExerciseIsRefusedOnceTheTimeIsOver() {
        long exercise = insertExercise("Minuté", 20, null, 60);
        startedAt(exercise, BOB, LocalDateTime.now().minusMinutes(61));

        Response answer = post("/exercises/" + exercise + "/submissions", "{\"studentId\": " + BOB + ", \"content\": \"code\"}");

        assertThat(answer.status()).isEqualTo(422);
        assertThat(answer.error()).startsWith("Temps écoulé : l'exercice durait 60 minutes et a été démarré à ");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM submission WHERE exercise_id = ?", Integer.class, exercise))
                .isZero();
    }

    private void startedAt(long exercise, long student, LocalDateTime when) {
        jdbc.update("INSERT INTO exercise_start (exercise_id, student_id, started_at) VALUES (?, ?, ?)",
                exercise, student, Timestamp.valueOf(when));
    }
}
