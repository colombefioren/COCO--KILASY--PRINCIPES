package hei.school.web;

import java.time.LocalDateTime;

import hei.school.application.ViewSubmission;
import hei.school.domain.Submission;

/**
 * A submission as the API shows it. A submission not graded yet has no points, no grade and no feedback at all,
 * so it is a different shape from a graded one.
 */
sealed interface SubmissionDetailJson {

    record NotGraded(long id, String exercise, long studentId, String content, String repoUrl,
                     LocalDateTime submittedAt, boolean late) implements SubmissionDetailJson {
    }

    record Graded(long id, String exercise, long studentId, String content, String repoUrl,
                  LocalDateTime submittedAt, boolean late, double rawPoints, double grade, String feedback)
            implements SubmissionDetailJson {
    }

    static SubmissionDetailJson of(ViewSubmission.View view) {
        Submission s = view.submission();
        if (!s.isGraded()) {
            return new NotGraded(s.id(), view.exerciseTitle(), s.studentId(), s.content(), s.repoUrl(),
                    s.submittedAt(), view.late());
        }
        return new Graded(s.id(), view.exerciseTitle(), s.studentId(), s.content(), s.repoUrl(), s.submittedAt(),
                view.late(), s.rawPoints().doubleValue(), view.grade().orElseThrow().doubleValue(), s.feedback());
    }
}
