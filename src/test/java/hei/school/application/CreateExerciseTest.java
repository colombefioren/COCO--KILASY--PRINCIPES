package hei.school.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import hei.school.domain.Exercise;

/** CreateExercise with an in-memory port. "Today" is 14 December 2026. */
class CreateExerciseTest {

    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneOffset.UTC);

    private final InMemoryExercises exercises = new InMemoryExercises();
    private final CreateExercise createExercise = new CreateExercise(exercises, NOW);

    private CreateExercise.Draft draft(String title, String deadline, Integer duration, Double maxPoints) {
        return new CreateExercise.Draft(title, null, deadline, duration, maxPoints, null);
    }

    @Test
    void aDeadlineTodayIsAccepted() {
        Exercise created = createExercise.create(draft("T", "2026-12-14", null, null));

        assertThat(created.deadline()).isEqualTo(LocalDate.of(2026, 12, 14));
    }

    @Test
    void aDeadlineYesterdayIsRefused() {
        assertThatThrownBy(() -> createExercise.create(draft("T", "2026-12-13", null, null)))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("L'échéance doit être dans le futur");
    }

    @Test
    void theDeadlineMustBeWrittenYearMonthDay() {
        assertThatThrownBy(() -> createExercise.create(draft("T", "14/12/2026", null, null)))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("L'échéance doit être au format AAAA-MM-JJ");
    }

    @Test
    void theDefaultScaleIsTwentyAndTheDefaultTeacherIsOne() {
        Exercise created = createExercise.create(draft("T", "2027-01-01", null, null));

        assertThat(created.maxPoints()).isEqualTo(20.0);
        assertThat(created.teacherId()).isEqualTo(1L);
        assertThat(exercises.findById(created.id())).contains(created);
    }

    @Test
    void theRulesAreCheckedInTheOrderOfTheFirstVersionOfTheApi() {
        // title, then "a deadline or a duration", then the deadline, then the duration, then the scale
        assertThatThrownBy(() -> createExercise.create(draft(" ", "bad", 0, 0.0)))
                .hasMessage("Le titre est obligatoire");
        assertThatThrownBy(() -> createExercise.create(draft("T", null, null, 0.0)))
                .hasMessageStartingWith("Il faut une échéance");
        assertThatThrownBy(() -> createExercise.create(draft("T", "bad", 0, 0.0)))
                .hasMessage("L'échéance doit être au format AAAA-MM-JJ");
        assertThatThrownBy(() -> createExercise.create(draft("T", "2027-01-01", 0, 0.0)))
                .hasMessage("La durée doit être positive");
        assertThatThrownBy(() -> createExercise.create(draft("T", "2027-01-01", 5, 0.0)))
                .hasMessage("Le barème doit être positif");
    }

    @Test
    void anExerciseCanBeTimedWithoutDeadline() {
        Exercise created = createExercise.create(draft("T", null, 90, null));

        assertThat(created.deadline()).isNull();
        assertThat(created.durationMinutes()).isEqualTo(90);
    }
}
