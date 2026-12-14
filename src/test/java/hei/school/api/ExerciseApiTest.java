package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** GET /exercises, GET /exercises/{id} and POST /exercises */
class ExerciseApiTest extends ApiTest {

    private static final String IN_ONE_WEEK = LocalDate.now().plusDays(7).toString();

    @Test
    void theListHoldsTheFiveDemoExercisesOrderedByDeadline() {
        Response answer = get("/exercises");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<List<String>>json("$[*].title")).containsExactly(
                "Tri à bulles", "Pile et file", "Requêtes SQL avec jointures",
                "API REST de réservation", "FizzBuzz piloté par les tests");
    }

    @Test
    void anExerciseWithoutDeadlineIsListedAfterThoseWithOne() {
        insertExercise("Minuté seul", 10, null, 90);

        Response answer = get("/exercises");

        assertThat(answer.<List<String>>json("$[*].title")).last().isEqualTo("Minuté seul");
    }

    @Test
    void anExerciseShowsAllItsProperties() {
        Response answer = get("/exercises/2");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<Integer>json("$.id")).isEqualTo(2);
        assertThat(answer.<Integer>json("$.teacherId")).isEqualTo(1);
        assertThat(answer.<String>json("$.title")).isEqualTo("Pile et file");
        assertThat(answer.<String>json("$.description"))
                .isEqualTo("Implémenter une pile et une file à partir d'une liste chaînée.");
        assertThat(answer.<Double>json("$.maxPoints")).isEqualTo(10.0);
        assertThat(answer.<String>json("$.deadline")).isEqualTo("2026-11-14");
        assertThat(answer.<Object>json("$.durationMinutes")).isNull();
    }

    @Test
    void aTimedExerciseShowsItsDuration() {
        long timed = insertExercise("Minuté", 10, null, 90);

        Response answer = get("/exercises/" + timed);

        assertThat(answer.<Integer>json("$.durationMinutes")).isEqualTo(90);
        assertThat(answer.<Object>json("$.deadline")).isNull();
    }

    @Test
    void anUnknownExerciseIsNotFound() {
        Response answer = get("/exercises/999");

        assertThat(answer.status()).isEqualTo(404);
        assertThat(answer.error()).isEqualTo("Exercice introuvable");
    }

    @Test
    void theTitleIsRequired() {
        Response answer = post("/exercises", "{\"deadline\": \"" + IN_ONE_WEEK + "\"}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Le titre est obligatoire");
    }

    @Test
    void aBlankTitleIsRefused() {
        Response answer = post("/exercises", "{\"title\": \"   \", \"deadline\": \"" + IN_ONE_WEEK + "\"}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Le titre est obligatoire");
    }

    @Test
    void aDeadlineOrADurationIsRequired() {
        Response answer = post("/exercises", "{\"title\": \"Sans délai\"}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Il faut une échéance (format AAAA-MM-JJ), une durée en minutes, ou les deux");
    }

    @Test
    void theDeadlineMustBeWrittenYearMonthDay() {
        Response answer = post("/exercises", "{\"title\": \"T\", \"deadline\": \"01/12/2030\"}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("L'échéance doit être au format AAAA-MM-JJ");
    }

    @Test
    void theDeadlineCannotBeInThePast() {
        Response answer = post("/exercises", "{\"title\": \"T\", \"deadline\": \"2020-01-01\"}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("L'échéance doit être dans le futur");
    }

    @Test
    void aDeadlineTodayIsAccepted() {
        Response answer = post("/exercises", "{\"title\": \"T\", \"deadline\": \"" + LocalDate.now() + "\"}");

        assertThat(answer.status()).isEqualTo(201);
    }

    @Test
    void theDurationMustBePositive() {
        Response answer = post("/exercises", "{\"title\": \"T\", \"durationMinutes\": 0}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("La durée doit être positive");
    }

    @Test
    void theScaleMustBePositive() {
        Response answer = post("/exercises", "{\"title\": \"T\", \"deadline\": \"" + IN_ONE_WEEK + "\", \"maxPoints\": 0}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Le barème doit être positif");
    }

    @Test
    void anExerciseIsCreatedWithItsDeadlineAndTheDefaultScaleAndTeacher() {
        Response answer = post("/exercises",
                "{\"title\": \"Recherche dichotomique\", \"description\": \"Coder la recherche\", \"deadline\": \"" + IN_ONE_WEEK + "\"}");

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.<String>json("$.title")).isEqualTo("Recherche dichotomique");
        assertThat(answer.<Double>json("$.maxPoints")).isEqualTo(20.0);
        assertThat(answer.<String>json("$.deadline")).isEqualTo(IN_ONE_WEEK);
        assertThat(answer.<Object>json("$.durationMinutes")).isNull();
        int id = answer.json("$.id");
        Map<String, Object> saved = jdbc.queryForMap("SELECT * FROM exercise WHERE id = ?", id);
        assertThat(saved.get("title")).isEqualTo("Recherche dichotomique");
        assertThat(saved.get("description")).isEqualTo("Coder la recherche");
        assertThat(saved.get("teacher_id")).isEqualTo(1L);
        assertThat((BigDecimal) saved.get("max_points")).isEqualByComparingTo("20");
    }

    @Test
    void theTeacherAndTheScaleCanBeChosen() {
        Response answer = post("/exercises",
                "{\"title\": \"T\", \"deadline\": \"" + IN_ONE_WEEK + "\", \"maxPoints\": 40, \"teacherId\": 2}");

        assertThat(answer.<Double>json("$.maxPoints")).isEqualTo(40.0);
        int id = answer.json("$.id");
        assertThat(jdbc.queryForObject("SELECT teacher_id FROM exercise WHERE id = ?", Long.class, id)).isEqualTo(2L);
    }

    @Test
    void anExerciseCanBeTimedWithoutDeadline() {
        Response answer = post("/exercises", "{\"title\": \"Minuté\", \"durationMinutes\": 90}");

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.<Integer>json("$.durationMinutes")).isEqualTo(90);
        assertThat(answer.<Object>json("$.deadline")).isNull();
    }

    @Test
    void anExerciseCanHaveBothADeadlineAndADuration() {
        Response answer = post("/exercises",
                "{\"title\": \"Minuté\", \"durationMinutes\": 60, \"deadline\": \"" + IN_ONE_WEEK + "\"}");

        assertThat(answer.status()).isEqualTo(201);
        assertThat(answer.<Integer>json("$.durationMinutes")).isEqualTo(60);
        assertThat(answer.<String>json("$.deadline")).isEqualTo(IN_ONE_WEEK);
    }

    @Test
    void aCreatedExerciseCanBeReadBack() {
        Response created = post("/exercises", "{\"title\": \"Relu\", \"deadline\": \"" + IN_ONE_WEEK + "\"}");
        int id = created.json("$.id");

        Response read = get("/exercises/" + id);

        assertThat(read.<String>json("$.title")).isEqualTo("Relu");
    }
}
