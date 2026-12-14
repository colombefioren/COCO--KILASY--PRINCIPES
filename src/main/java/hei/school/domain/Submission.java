package hei.school.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * What a student handed in for an exercise. The points are the ones the teacher entered on the scale of the
 * exercise, null while the submission is not graded.
 */
public record Submission(long id, long exerciseId, long studentId, String content, String repoUrl,
                         LocalDateTime submittedAt, BigDecimal rawPoints, String feedback) {

    public boolean isGraded() {
        return rawPoints != null;
    }

    /** The same submission once the teacher graded it. */
    public Submission graded(BigDecimal points, String teacherFeedback) {
        return new Submission(id, exerciseId, studentId, content, repoUrl, submittedAt, points, teacherFeedback);
    }

    public boolean isLate(Exercise exercise) {
        return exercise.window().isLate(submittedAt);
    }

    /** The grade out of 20 after the late penalty. Only a graded submission has one. */
    public BigDecimal penalizedGrade(Exercise exercise) {
        return GradeRules.penalizedGrade(rawPoints, BigDecimal.valueOf(exercise.maxPoints()),
                exercise.window(), submittedAt);
    }
}
