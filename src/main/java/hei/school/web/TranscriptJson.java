package hei.school.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import hei.school.application.ViewTranscript.Line;
import hei.school.application.ViewTranscript.Transcript;
import hei.school.domain.Submission;
import hei.school.domain.SubmissionWindow;

/** The public shape of a transcript. Some properties only exist for some lines. */
final class TranscriptJson {

    private TranscriptJson() {
    }

    static Map<String, Object> of(Transcript transcript) {
        List<Map<String, Object>> lines = new ArrayList<>();
        for (Line line : transcript.lines()) {
            lines.add(lineOf(line));
        }
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("reference", transcript.student().reference());
        json.put("student", transcript.student().fullName());
        json.put("email", transcript.student().email());
        json.put("cohort", transcript.student().cohort());
        json.put("exercises", lines);
        json.put("average", transcript.average().orElse(null));
        return json;
    }

    private static Map<String, Object> lineOf(Line line) {
        SubmissionWindow window = line.exercise().window();
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("exercise", line.exercise().title());
        json.put("deadline", window.deadline());
        if (window.isTimed()) {
            json.put("durationMinutes", window.durationMinutes());
        }
        if (line.submission().isPresent()) {
            Submission submission = line.submission().get();
            json.put("submittedAt", submission.submittedAt());
            json.put("late", line.late());
            line.minutesUsed().ifPresent(minutes -> json.put("timeUsedMinutes", minutes));
        }
        json.put("status", line.status().label());
        json.put("grade", line.grade().orElse(null));
        if (line.grade().isPresent()) {
            json.put("feedback", line.submission().orElseThrow().feedback());
        }
        return json;
    }
}
