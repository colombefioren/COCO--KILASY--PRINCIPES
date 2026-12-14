package hei.school.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** StartExercise with in-memory ports. "Now" is 14 December 2026, 09:00. */
class StartExerciseTest {

    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneOffset.UTC);

    private final InMemoryExercises exercises = new InMemoryExercises();
    private final InMemoryStudents students = new InMemoryStudents();
    private final InMemoryExerciseStarts starts = new InMemoryExerciseStarts();
    private final StartExercise startExercise = new StartExercise(exercises, students, starts, NOW);
    private final Student alice = students.add("Alice");
    private final Exercise timed = exercises.add("Minuté", 20, null, 90);

    @Test
    void theFirstStartRecordsTheMomentAndAnnouncesTheEnd() {
        StartExercise.Started started = startExercise.start(timed.id(), alice.id());

        assertThat(started.firstStart()).isTrue();
        assertThat(started.startedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 0));
        assertThat(started.endsAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 10, 30));
        assertThat(started.durationMinutes()).isEqualTo(90);
        assertThat(starts.find(timed.id(), alice.id())).contains(LocalDateTime.of(2026, 12, 14, 9, 0));
    }

    @Test
    void startingAgainKeepsTheFirstStart() {
        starts.save(timed.id(), alice.id(), LocalDateTime.of(2026, 12, 14, 8, 0));

        StartExercise.Started started = startExercise.start(timed.id(), alice.id());

        assertThat(started.firstStart()).isFalse();
        assertThat(started.startedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 8, 0));
        assertThat(started.endsAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 30));
    }

    @Test
    void anExerciseWithoutDurationCannotBeStarted() {
        Exercise notTimed = exercises.add("Sans durée", 20, LocalDate.of(2027, 1, 1), null);

        assertThatThrownBy(() -> startExercise.start(notTimed.id(), alice.id()))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("Cet exercice n'est pas minuté");
    }

    @Test
    void theExerciseIsCheckedBeforeTheStudent() {
        Exercise notTimed = exercises.add("Sans durée", 20, LocalDate.of(2027, 1, 1), null);

        assertThatThrownBy(() -> startExercise.start(notTimed.id(), 999))
                .hasMessage("Cet exercice n'est pas minuté");
        assertThatThrownBy(() -> startExercise.start(999, alice.id()))
                .hasMessage("Exercice introuvable");
        assertThatThrownBy(() -> startExercise.start(timed.id(), 999))
                .hasMessage("Étudiant introuvable");
    }
}
