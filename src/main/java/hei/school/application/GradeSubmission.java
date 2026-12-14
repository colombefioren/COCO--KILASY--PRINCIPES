package hei.school.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;
import hei.school.domain.Student;
import hei.school.domain.Submission;

/**
 * A teacher grades a submission with points on the scale of the exercise. The grade is saved first, then the
 * student is told: a failing notification never undoes the grade.
 */
@Service
public class GradeSubmission {

    /** What the teacher is told. The points are the ones received, the grade is out of 20 after the late penalty. */
    public record Graded(long submissionId, double rawPoints, double maxPoints, double grade, boolean late,
                         String feedback) {
    }

    private final SubmissionRepository submissions;
    private final ExerciseRepository exercises;
    private final StudentRepository students;
    private final GradeNotifications notifications;
    private final Clock clock;

    public GradeSubmission(SubmissionRepository submissions, ExerciseRepository exercises,
                           StudentRepository students, GradeNotifications notifications, Clock clock) {
        this.submissions = submissions;
        this.exercises = exercises;
        this.students = students;
        this.notifications = notifications;
        this.clock = clock;
    }

    public Graded grade(long submissionId, double points, String feedback) {
        Submission submission = submissions.findById(submissionId)
                .orElseThrow(() -> new NotFoundException("Soumission introuvable"));
        Exercise exercise = exercises.findById(submission.exerciseId()).orElseThrow(
                () -> new IllegalStateException("Submission " + submissionId + " refers to an unknown exercise"));
        if (points < 0 || points > exercise.maxPoints()) {
            throw new InvalidInputException("Les points doivent être entre 0 et " + exercise.maxPoints());
        }

        submissions.saveGrade(submissionId, points, feedback, LocalDateTime.now(clock));

        BigDecimal grade = submission.graded(BigDecimal.valueOf(points), feedback).penalizedGrade(exercise);
        Student student = students.findById(submission.studentId()).orElseThrow(
                () -> new IllegalStateException("Submission " + submissionId + " refers to an unknown student"));
        notifications.publish(new GradePublished(student.fullName(), student.email(), student.phone(),
                exercise.title(), grade.doubleValue(), feedback));

        return new Graded(submissionId, points, exercise.maxPoints(), grade.doubleValue(),
                submission.isLate(exercise), feedback);
    }
}
