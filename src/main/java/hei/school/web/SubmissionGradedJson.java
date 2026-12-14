package hei.school.web;

import hei.school.application.GradeSubmission;

/** The answer to the grading of a submission: the points as received, the grade out of 20 after the penalty. */
record SubmissionGradedJson(long id, double rawPoints, double maxPoints, double grade, boolean late,
                            String feedback) {

    static SubmissionGradedJson of(GradeSubmission.Graded graded) {
        return new SubmissionGradedJson(graded.submissionId(), graded.rawPoints(), graded.maxPoints(),
                graded.grade(), graded.late(), graded.feedback());
    }
}
