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

/** SubmitExercise with in-memory ports. "Now" is Monday 14 December 2026, 09:00. */
class SubmitExerciseTest {

    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneOffset.UTC);
    private static final String LINK = "https://github.com/alice/api";

    private final InMemoryExercises exercises = new InMemoryExercises();
    private final InMemoryStudents students = new InMemoryStudents();
    private final InMemorySubmissions submissions = new InMemorySubmissions();
    private final InMemoryExerciseStarts starts = new InMemoryExerciseStarts();
    private final SubmitExercise submitExercise = new SubmitExercise(exercises, students, submissions, starts, NOW);
    private final Student alice = students.add("Alice");

    @Test
    void aSubmissionOnTheDayOfTheDeadlineIsNotLate() {
        Exercise dueToday = exercises.add("Dû aujourd'hui", 20, LocalDate.of(2026, 12, 14), null);

        SubmitExercise.Receipt receipt = submitExercise.submit(dueToday.id(), alice.id(), "code", null);

        assertThat(receipt.late()).isFalse();
        assertThat(receipt.submittedAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 0));
        assertThat(submissions.findById(receipt.submissionId())).isPresent();
    }

    @Test
    void aSubmissionTheDayAfterTheDeadlineIsLate() {
        Exercise dueYesterday = exercises.add("Dû hier", 20, LocalDate.of(2026, 12, 13), null);

        SubmitExercise.Receipt receipt = submitExercise.submit(dueYesterday.id(), alice.id(), "code", null);

        assertThat(receipt.late()).isTrue();
    }

    @Test
    void aSubmissionNeedsCodeOrAGithubLink() {
        Exercise exercise = exercises.add("Ouvert", 20, LocalDate.of(2027, 1, 1), null);

        assertThatThrownBy(() -> submitExercise.submit(exercise.id(), alice.id(), "  ", null))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("Il faut du code ou un lien vers un dépôt GitHub");
    }

    @Test
    void theLinkMustPointToGithub() {
        Exercise exercise = exercises.add("Ouvert", 20, LocalDate.of(2027, 1, 1), null);

        assertThatThrownBy(() -> submitExercise.submit(exercise.id(), alice.id(), null, "https://gitlab.com/alice/api"))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("Le lien doit pointer vers GitHub");
    }

    @Test
    void aStudentSubmitsOnlyOncePerExercise() {
        Exercise exercise = exercises.add("Ouvert", 20, LocalDate.of(2027, 1, 1), null);
        submitExercise.submit(exercise.id(), alice.id(), null, LINK);

        assertThatThrownBy(() -> submitExercise.submit(exercise.id(), alice.id(), "again", null))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Cet étudiant a déjà soumis cet exercice");
    }

    @Test
    void theExerciseIsLookedUpBeforeTheStudent() {
        assertThatThrownBy(() -> submitExercise.submit(999, 999, "code", null))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Exercice introuvable");
    }

    @Test
    void anUnknownStudentIsNotFound() {
        Exercise exercise = exercises.add("Ouvert", 20, LocalDate.of(2027, 1, 1), null);

        assertThatThrownBy(() -> submitExercise.submit(exercise.id(), 999, "code", null))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Étudiant introuvable");
    }

    @Test
    void aTimedExerciseMustBeStartedBeforeItIsSubmitted() {
        Exercise timed = exercises.add("Minuté", 20, null, 60);

        assertThatThrownBy(() -> submitExercise.submit(timed.id(), alice.id(), "code", null))
                .isInstanceOf(UnprocessableException.class)
                .hasMessageContaining("démarrez-le avec POST /exercises/" + timed.id() + "/start");
    }

    @Test
    void aTimedExerciseIsAcceptedUntilTheLastMinute() {
        Exercise timed = exercises.add("Minuté", 20, null, 60);
        starts.save(timed.id(), alice.id(), LocalDateTime.of(2026, 12, 14, 8, 0)); // ends at 09:00 exactly

        SubmitExercise.Receipt receipt = submitExercise.submit(timed.id(), alice.id(), "code", null);

        assertThat(receipt.late()).isFalse();
    }

    @Test
    void aTimedExerciseIsRefusedOneMinuteAfterTheEnd() {
        Exercise timed = exercises.add("Minuté", 20, null, 60);
        starts.save(timed.id(), alice.id(), LocalDateTime.of(2026, 12, 14, 7, 59)); // ended at 08:59

        assertThatThrownBy(() -> submitExercise.submit(timed.id(), alice.id(), "code", null))
                .isInstanceOf(UnprocessableException.class)
                .hasMessage("Temps écoulé : l'exercice durait 60 minutes et a été démarré à 2026-12-14T07:59");
        assertThat(submissions.existsFor(timed.id(), alice.id())).isFalse();
    }
}
