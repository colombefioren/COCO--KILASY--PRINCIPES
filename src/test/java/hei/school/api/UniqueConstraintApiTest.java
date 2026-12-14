package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import hei.school.application.ConflictException;
import hei.school.application.ExerciseStartRepository;
import hei.school.application.SubmissionRepository;

/**
 * Two requests can pass the "already submitted?" check at the same moment. The database then refuses the second
 * insert. That refusal must be the same business answer as the check (a 409), not an internal error.
 */
class UniqueConstraintApiTest extends ApiTest {

    private static final long BOB = 2;

    @Autowired
    private SubmissionRepository submissions;

    @Autowired
    private ExerciseStartRepository starts;

    @Test
    void aSecondSubmissionOfTheSameExerciseIsAConflictEvenWhenTheCheckWasPassed() {
        long exercise = insertOpenExercise();
        LocalDateTime now = LocalDateTime.of(2026, 12, 14, 9, 0);
        submissions.save(exercise, BOB, "first", null, now);

        assertThatThrownBy(() -> submissions.save(exercise, BOB, "second", null, now))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Cet étudiant a déjà soumis cet exercice");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM submission WHERE exercise_id = ?", Integer.class, exercise))
                .isEqualTo(1);
    }

    @Test
    void aSecondStartOfTheSameExerciseIsAConflictEvenWhenTheCheckWasPassed() {
        long timed = insertExercise("Minuté", 20, null, 60);
        LocalDateTime now = LocalDateTime.of(2026, 12, 14, 9, 0);
        starts.save(timed, BOB, now);

        assertThatThrownBy(() -> starts.save(timed, BOB, now.plusMinutes(1)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Cet exercice est déjà démarré pour cet étudiant");
    }
}
