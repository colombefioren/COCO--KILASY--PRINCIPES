package hei.school.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;
import hei.school.domain.Student;
import hei.school.domain.Submission;

/** The grade transcript of a student: one line per exercise, and the average of the graded ones. */
@Service
public class ViewTranscript {

    /** Where a student stands for an exercise. The label is the one shown in the transcript. */
    public enum Status {
        NOT_HANDED_IN("NON RENDU"),
        TO_HAND_IN("À RENDRE"),
        WAITING_FOR_CORRECTION("EN ATTENTE DE CORRECTION"),
        GRADED("CORRIGÉ");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /**
     * One exercise of the transcript. The submission is empty when nothing was handed in. The grade is empty
     * until the submission is graded. The time used is only known for a timed exercise the student started.
     */
    public record Line(Exercise exercise, Status status, Optional<Submission> submission, boolean late,
                       Optional<BigDecimal> grade, Optional<Long> minutesUsed) {
    }

    /** The average is empty while nothing is graded. */
    public record Transcript(Student student, List<Line> lines, Optional<BigDecimal> average) {
    }

    private final StudentRepository students;
    private final ExerciseRepository exercises;
    private final SubmissionRepository submissions;
    private final ExerciseStartRepository starts;
    private final Clock clock;

    public ViewTranscript(StudentRepository students, ExerciseRepository exercises, SubmissionRepository submissions,
                          ExerciseStartRepository starts, Clock clock) {
        this.students = students;
        this.exercises = exercises;
        this.submissions = submissions;
        this.starts = starts;
        this.clock = clock;
    }

    public Transcript of(long studentId) {
        Student student = students.getById(studentId);
        Map<Long, Submission> submissionByExercise = submissions.findByStudent(studentId).stream()
                .collect(Collectors.toMap(Submission::exerciseId, Function.identity()));
        Map<Long, LocalDateTime> startByExercise = starts.findByStudent(studentId);

        List<Line> lines = new ArrayList<>();
        for (Exercise exercise : exercises.findAll()) {
            lines.add(lineOf(exercise, Optional.ofNullable(submissionByExercise.get(exercise.id())),
                    Optional.ofNullable(startByExercise.get(exercise.id()))));
        }
        return new Transcript(student, lines, averageOf(lines));
    }

    private Line lineOf(Exercise exercise, Optional<Submission> submission, Optional<LocalDateTime> start) {
        if (submission.isEmpty()) {
            boolean deadlinePassed = exercise.window().hasDeadline() && exercise.deadline().isBefore(LocalDate.now(clock));
            return new Line(exercise, deadlinePassed ? Status.NOT_HANDED_IN : Status.TO_HAND_IN, submission, false,
                    Optional.empty(), Optional.empty());
        }
        Submission handedIn = submission.get();
        Optional<Long> minutesUsed = exercise.window().isTimed()
                ? start.map(startedAt -> minutesBetween(startedAt, handedIn.submittedAt()))
                : Optional.empty();
        if (!handedIn.isGraded()) {
            return new Line(exercise, Status.WAITING_FOR_CORRECTION, submission, handedIn.isLate(exercise),
                    Optional.empty(), minutesUsed);
        }
        return new Line(exercise, Status.GRADED, submission, handedIn.isLate(exercise),
                Optional.of(handedIn.penalizedGrade(exercise)), minutesUsed);
    }

    private static long minutesBetween(LocalDateTime start, LocalDateTime end) {
        return Duration.between(start, end).toMinutes();
    }

    private static Optional<BigDecimal> averageOf(List<Line> lines) {
        List<BigDecimal> grades = lines.stream().flatMap(line -> line.grade().stream()).toList();
        if (grades.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal total = grades.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(total.divide(new BigDecimal(grades.size()), 2, RoundingMode.HALF_UP));
    }
}
