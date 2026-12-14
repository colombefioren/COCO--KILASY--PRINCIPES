package hei.school.application;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;
import hei.school.domain.Submission;

/** Shows a submission with its exercise, whether it is late and, once graded, the grade after the penalty. */
@Service
public class ViewSubmission {

    public record View(Submission submission, String exerciseTitle, boolean late, Optional<BigDecimal> grade) {
    }

    private final SubmissionRepository submissions;
    private final ExerciseRepository exercises;

    public ViewSubmission(SubmissionRepository submissions, ExerciseRepository exercises) {
        this.submissions = submissions;
        this.exercises = exercises;
    }

    public View view(long submissionId) {
        Submission submission = submissions.findById(submissionId)
                .orElseThrow(() -> new NotFoundException("Soumission introuvable"));
        Exercise exercise = exercises.findById(submission.exerciseId()).orElseThrow(
                () -> new IllegalStateException("Submission " + submissionId + " refers to an unknown exercise"));
        Optional<BigDecimal> grade = submission.isGraded()
                ? Optional.of(submission.penalizedGrade(exercise))
                : Optional.empty();
        return new View(submission, exercise.title(), submission.isLate(exercise), grade);
    }
}
