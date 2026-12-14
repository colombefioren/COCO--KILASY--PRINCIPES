package hei.school.domain;

import java.time.LocalDate;

/** An exercise a teacher publishes. It can have a deadline, a duration in minutes, or both. */
public record Exercise(Long id, Long teacherId, String title, String description, double maxPoints,
                       LocalDate deadline, Integer durationMinutes) {

    public SubmissionWindow window() {
        return new SubmissionWindow(deadline, durationMinutes);
    }
}
