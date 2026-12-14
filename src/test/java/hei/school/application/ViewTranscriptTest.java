package hei.school.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import hei.school.application.ViewTranscript.Line;
import hei.school.application.ViewTranscript.Status;
import hei.school.application.ViewTranscript.Transcript;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** ViewTranscript with in-memory ports. "Today" is 14 December 2026. */
class ViewTranscriptTest {

    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneOffset.UTC);

    private final InMemoryExercises exercises = new InMemoryExercises();
    private final InMemoryStudents students = new InMemoryStudents();
    private final InMemorySubmissions submissions = new InMemorySubmissions();
    private final InMemoryExerciseStarts starts = new InMemoryExerciseStarts();
    private final ViewTranscript viewTranscript = new ViewTranscript(students, exercises, submissions, starts, NOW);
    private final Student alice = students.add("Alice");

    private Line lineOf(Exercise exercise) {
        return viewTranscript.of(alice.id()).lines().stream()
                .filter(line -> line.exercise().equals(exercise)).findFirst().orElseThrow();
    }

    @Test
    void anUnknownStudentIsNotFound() {
        assertThatThrownBy(() -> viewTranscript.of(999))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Étudiant introuvable");
    }

    @Test
    void anExercisePastItsDeadlineAndNeverSubmittedIsNotHandedIn() {
        Exercise pastDue = exercises.add("Échu", 20, LocalDate.of(2026, 12, 13), null);

        assertThat(lineOf(pastDue).status()).isEqualTo(Status.NOT_HANDED_IN);
    }

    @Test
    void anExerciseDueTodayAndNeverSubmittedIsStillToHandIn() {
        Exercise dueToday = exercises.add("Aujourd'hui", 20, LocalDate.of(2026, 12, 14), null);

        assertThat(lineOf(dueToday).status()).isEqualTo(Status.TO_HAND_IN);
    }

    @Test
    void aSubmissionNotGradedYetIsWaitingForCorrection() {
        Exercise exercise = exercises.add("Rendu", 20, LocalDate.of(2026, 12, 1), null);
        submissions.add(exercise.id(), alice.id(), LocalDateTime.of(2026, 12, 1, 10, 0), null);

        Line line = lineOf(exercise);

        assertThat(line.status()).isEqualTo(Status.WAITING_FOR_CORRECTION);
        assertThat(line.grade()).isEmpty();
    }

    @Test
    void aLateGradedSubmissionShowsTheGradeAfterThePenalty() {
        Exercise exercise = exercises.add("Rendu", 20, LocalDate.of(2026, 11, 10), null);
        submissions.add(exercise.id(), alice.id(), LocalDateTime.of(2026, 11, 11, 2, 0), new BigDecimal("16"));

        Line line = lineOf(exercise);

        assertThat(line.status()).isEqualTo(Status.GRADED);
        assertThat(line.late()).isTrue();
        assertThat(line.grade()).contains(new BigDecimal("14.4"));
    }

    @Test
    void theTimeUsedIsKnownForATimedExerciseTheStudentStarted() {
        Exercise timed = exercises.add("Minuté", 20, null, 60);
        starts.save(timed.id(), alice.id(), LocalDateTime.of(2026, 12, 1, 10, 0));
        submissions.add(timed.id(), alice.id(), LocalDateTime.of(2026, 12, 1, 10, 25), null);

        assertThat(lineOf(timed).minutesUsed()).contains(25L);
    }

    @Test
    void theAverageIsRoundedHalfUpToTwoDecimals() {
        // grades 16.0, 17.0 and 16.1: the mean is 16.3666...
        double[] points = {16, 17, 16.1};
        for (int i = 0; i < points.length; i++) {
            Exercise exercise = exercises.add("E" + i, 20, LocalDate.of(2026, 11, 1 + i), null);
            submissions.add(exercise.id(), alice.id(), LocalDateTime.of(2026, 10, 30, 10, 0), BigDecimal.valueOf(points[i]));
        }

        Transcript transcript = viewTranscript.of(alice.id());

        assertThat(transcript.average()).contains(new BigDecimal("16.37"));
    }

    @Test
    void theAverageIsEmptyWhileNothingIsGraded() {
        exercises.add("Rien", 20, LocalDate.of(2026, 12, 1), null);

        assertThat(viewTranscript.of(alice.id()).average()).isEmpty();
    }

    @Test
    void theLinesFollowTheOrderOfTheDeadlines() {
        exercises.add("Dernier", 20, LocalDate.of(2027, 2, 1), null);
        exercises.add("Premier", 20, LocalDate.of(2026, 11, 1), null);
        exercises.add("Sans échéance", 20, null, 30);

        List<String> titles = viewTranscript.of(alice.id()).lines().stream().map(l -> l.exercise().title()).toList();

        assertThat(titles).containsExactly("Premier", "Dernier", "Sans échéance");
    }
}
