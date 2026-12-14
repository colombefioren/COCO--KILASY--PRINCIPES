package hei.school.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import hei.school.application.ExportGrades.Row;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/** ExportGrades with in-memory ports. */
class ExportGradesTest {

    private final InMemoryExercises exercises = new InMemoryExercises();
    private final InMemoryStudents students = new InMemoryStudents();
    private final InMemorySubmissions submissions = new InMemorySubmissions();
    private final ExportGrades exportGrades = new ExportGrades(students, exercises, submissions);

    @Test
    void theRowsAreOrderedByStudentNameThenByDeadline() {
        Student bob = students.add("Bob");
        Student alice = students.add("Alice");
        Exercise early = exercises.add("Tôt", 20, LocalDate.of(2026, 11, 1), null);
        Exercise late = exercises.add("Tard", 20, LocalDate.of(2026, 12, 1), null);
        submissions.add(late.id(), bob.id(), LocalDateTime.of(2026, 11, 30, 10, 0), null);
        submissions.add(late.id(), alice.id(), LocalDateTime.of(2026, 11, 30, 10, 0), null);
        submissions.add(early.id(), alice.id(), LocalDateTime.of(2026, 10, 30, 10, 0), null);

        List<String> order = exportGrades.rows().stream()
                .map(row -> row.student().fullName() + "/" + row.exercise().title()).toList();

        assertThat(order).containsExactly("Alice/Tôt", "Alice/Tard", "Bob/Tard");
    }

    @Test
    void aGradedLateSubmissionShowsTheLateFlagAndTheGradeAfterThePenalty() {
        Student alice = students.add("Alice");
        Exercise exercise = exercises.add("Tri", 20, LocalDate.of(2026, 11, 10), null);
        submissions.add(exercise.id(), alice.id(), LocalDateTime.of(2026, 11, 11, 2, 0), new BigDecimal("16"));

        Row row = exportGrades.rows().get(0);

        assertThat(row.late()).isTrue();
        assertThat(row.grade()).contains(new BigDecimal("14.4"));
    }

    @Test
    void aSubmissionNotGradedYetHasNoGrade() {
        Student alice = students.add("Alice");
        Exercise exercise = exercises.add("Tri", 20, LocalDate.of(2026, 11, 10), null);
        submissions.add(exercise.id(), alice.id(), LocalDateTime.of(2026, 11, 9, 10, 0), null);

        assertThat(exportGrades.rows().get(0).grade()).isEmpty();
    }

    @Test
    void anExerciseWithoutDeadlineComesAfterTheOnesWithADeadline() {
        Student alice = students.add("Alice");
        Exercise timed = exercises.add("Minuté", 20, null, 30);
        Exercise dated = exercises.add("Daté", 20, LocalDate.of(2026, 11, 10), null);
        submissions.add(timed.id(), alice.id(), LocalDateTime.of(2026, 11, 9, 10, 0), null);
        submissions.add(dated.id(), alice.id(), LocalDateTime.of(2026, 11, 9, 10, 0), null);

        List<String> titles = exportGrades.rows().stream().map(row -> row.exercise().title()).toList();

        assertThat(titles).containsExactly("Daté", "Minuté");
    }
}
