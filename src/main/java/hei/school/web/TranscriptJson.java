package hei.school.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import hei.school.application.ViewTranscript.Line;
import hei.school.application.ViewTranscript.Transcript;
import hei.school.domain.Submission;
import hei.school.domain.SubmissionWindow;

/**
 * The public shape of a transcript. A line has one shape for each situation of the student, because some properties
 * only exist in some of them: a line never handed in has no submission date, a line not graded yet has no feedback.
 */
record TranscriptJson(String reference, String student, String email, String cohort, List<LineJson> exercises,
                      BigDecimal average) {

    static TranscriptJson of(Transcript transcript) {
        return new TranscriptJson(transcript.student().reference(), transcript.student().fullName(),
                transcript.student().email(), transcript.student().cohort(),
                transcript.lines().stream().map(TranscriptJson::lineOf).toList(),
                transcript.average().orElse(null));
    }

    private static LineJson lineOf(Line line) {
        SubmissionWindow window = line.exercise().window();
        String title = line.exercise().title();
        String status = line.status().label();
        Integer duration = window.isTimed() ? window.durationMinutes() : null;
        if (line.submission().isEmpty()) {
            return new LineJson.NotSubmitted(title, window.deadline(), duration, status, null);
        }
        Submission submission = line.submission().get();
        Long minutesUsed = line.minutesUsed().orElse(null);
        if (line.grade().isEmpty()) {
            return new LineJson.NotGraded(title, window.deadline(), duration, submission.submittedAt(), line.late(),
                    minutesUsed, status, null);
        }
        return new LineJson.Graded(title, window.deadline(), duration, submission.submittedAt(), line.late(),
                minutesUsed, status, line.grade().get(), submission.feedback());
    }

    /**
     * One line of the transcript. Null properties are left out where the shape says so
     * ({@code duration}, {@code minutesUsed}); the deadline and the grade are always written, even when null.
     */
    sealed interface LineJson {

        @JsonInclude(JsonInclude.Include.ALWAYS)
        record NotSubmitted(String exercise, LocalDate deadline,
                            @JsonInclude(JsonInclude.Include.NON_NULL) Integer durationMinutes,
                            String status, BigDecimal grade) implements LineJson {
        }

        @JsonInclude(JsonInclude.Include.ALWAYS)
        record NotGraded(String exercise, LocalDate deadline,
                         @JsonInclude(JsonInclude.Include.NON_NULL) Integer durationMinutes,
                         LocalDateTime submittedAt, boolean late,
                         @JsonInclude(JsonInclude.Include.NON_NULL) Long timeUsedMinutes,
                         String status, BigDecimal grade) implements LineJson {
        }

        @JsonInclude(JsonInclude.Include.ALWAYS)
        record Graded(String exercise, LocalDate deadline,
                      @JsonInclude(JsonInclude.Include.NON_NULL) Integer durationMinutes,
                      LocalDateTime submittedAt, boolean late,
                      @JsonInclude(JsonInclude.Include.NON_NULL) Long timeUsedMinutes,
                      String status, BigDecimal grade, String feedback) implements LineJson {
        }
    }
}
