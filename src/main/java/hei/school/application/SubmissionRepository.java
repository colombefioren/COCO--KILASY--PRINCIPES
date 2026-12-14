package hei.school.application;

import java.time.LocalDateTime;
import java.util.Optional;

import hei.school.domain.Submission;

/** Port: how the application stores the submissions of students. */
public interface SubmissionRepository {

    /** True when this student already submitted this exercise. */
    boolean existsFor(long exerciseId, long studentId);

    /** Stores a new submission, not graded yet, and returns its id. */
    long save(long exerciseId, long studentId, String content, String repoUrl, LocalDateTime submittedAt);

    Optional<Submission> findById(long id);
}
