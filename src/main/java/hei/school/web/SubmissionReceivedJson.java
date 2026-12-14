package hei.school.web;

import java.time.LocalDateTime;

import hei.school.application.SubmitExercise;

/** The answer to a submission. */
record SubmissionReceivedJson(long id, LocalDateTime submittedAt, boolean late, String message) {

    static SubmissionReceivedJson of(SubmitExercise.Receipt receipt) {
        String message = receipt.late() ? "Soumission enregistrée, mais en retard" : "Soumission enregistrée";
        return new SubmissionReceivedJson(receipt.submissionId(), receipt.submittedAt(), receipt.late(), message);
    }
}
