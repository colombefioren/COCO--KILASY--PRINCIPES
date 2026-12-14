package hei.school.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import hei.school.domain.Exercise;
import hei.school.domain.Student;
import hei.school.domain.Submission;

/**
 * GradeSubmission with in-memory ports and a fixed clock: no Spring, no database, no mail server, no real time.
 * This is what depending on abstractions buys: the rule is tested alone, in milliseconds.
 */
class GradeSubmissionTest {

    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-14T09:00:00Z"), ZoneOffset.UTC);

    private final InMemoryExercises exercises = new InMemoryExercises();
    private final InMemoryStudents students = new InMemoryStudents();
    private final InMemorySubmissions submissions = new InMemorySubmissions();
    private final List<GradePublished> published = new ArrayList<>();
    private final Student alice = students.add("Alice");
    private final Exercise bubbleSort = exercises.add("Tri à bulles", 20, LocalDate.of(2026, 11, 10), null);

    private GradeSubmission gradeSubmission(GradeNotifier... notifiers) {
        List<GradeNotifier> all = new ArrayList<>(List.of(notifiers));
        all.add(published::add);
        return new GradeSubmission(submissions, exercises, students, new GradeNotifications(all), NOW);
    }

    private Submission submittedOn(LocalDateTime when) {
        return submissions.add(bubbleSort.id(), alice.id(), when, null);
    }

    @Test
    void theGradeIsSavedWithItsFeedbackAndTheMomentOfTheGrading() {
        Submission onTime = submittedOn(LocalDateTime.of(2026, 11, 9, 18, 0));

        gradeSubmission().grade(onTime.id(), 15, "Bien");

        Submission saved = submissions.findById(onTime.id()).orElseThrow();
        assertThat(saved.rawPoints()).isEqualByComparingTo("15");
        assertThat(saved.feedback()).isEqualTo("Bien");
        assertThat(submissions.gradedAt(onTime.id())).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 0));
    }

    @Test
    void theStudentIsToldTheGradeAfterThePenalty() {
        // handed in on 13 November at 10:00, the deadline day was 10 November: 3 started days late
        Submission late = submittedOn(LocalDateTime.of(2026, 11, 13, 10, 0));

        GradeSubmission.Graded graded = gradeSubmission().grade(late.id(), 16, null);

        assertThat(graded.late()).isTrue();
        assertThat(graded.grade()).isEqualTo(11.2);
        assertThat(published).singleElement().satisfies(event -> {
            assertThat(event.studentName()).isEqualTo("Alice");
            assertThat(event.email()).isEqualTo("alice@kilasy.test");
            assertThat(event.exerciseTitle()).isEqualTo("Tri à bulles");
            assertThat(event.grade()).isEqualTo(11.2);
        });
    }

    @Test
    void pointsAboveTheScaleAreRefusedAndNothingIsSavedNorSent() {
        Submission onTime = submittedOn(LocalDateTime.of(2026, 11, 9, 18, 0));

        assertThatThrownBy(() -> gradeSubmission().grade(onTime.id(), 20.5, null))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("Les points doivent être entre 0 et 20.0");

        assertThat(submissions.findById(onTime.id()).orElseThrow().isGraded()).isFalse();
        assertThat(published).isEmpty();
    }

    @Test
    void negativePointsAreRefused() {
        Submission onTime = submittedOn(LocalDateTime.of(2026, 11, 9, 18, 0));

        assertThatThrownBy(() -> gradeSubmission().grade(onTime.id(), -1, null))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void anUnknownSubmissionIsNotFound() {
        assertThatThrownBy(() -> gradeSubmission().grade(999, 10, null))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Soumission introuvable");
    }

    @Test
    void aFailingNonCriticalNotifierDoesNotUndoTheGrade() {
        Submission onTime = submittedOn(LocalDateTime.of(2026, 11, 9, 18, 0));
        GradeNotifier smsDown = event -> {
            throw new IllegalStateException("SMS provider down");
        };

        GradeSubmission.Graded graded = gradeSubmission(smsDown).grade(onTime.id(), 15, null);

        assertThat(graded.grade()).isEqualTo(15.0);
        assertThat(submissions.findById(onTime.id()).orElseThrow().rawPoints()).isEqualByComparingTo("15");
        assertThat(published).hasSize(1);
    }

    @Test
    void aFailingCriticalNotifierFailsTheRequestButTheGradeStaysSaved() {
        Submission onTime = submittedOn(LocalDateTime.of(2026, 11, 9, 18, 0));
        GradeNotifier mailDown = new GradeNotifier() {
            @Override
            public void send(GradePublished event) {
                throw new IllegalStateException("mail server down");
            }

            @Override
            public boolean isCritical() {
                return true;
            }
        };

        assertThatThrownBy(() -> gradeSubmission(mailDown).grade(onTime.id(), 15, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(submissions.findById(onTime.id()).orElseThrow().rawPoints()).isEqualByComparingTo(new BigDecimal("15"));
    }
}
