package hei.school.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import hei.school.domain.Submission;

/** Port: how the application stores the submissions of students. */
public interface SubmissionRepository {

    /** True when this student already submitted this exercise. */
    boolean existsFor(long exerciseId, long studentId);

    /** Stores a new submission, not graded yet, and returns its id. */
    long save(long exerciseId, long studentId, String content, String repoUrl, LocalDateTime submittedAt);

    Optional<Submission> findById(long id);

    /** The submission, or a refused request when it does not exist. */
    default Submission getById(long id) {
        return findById(id).orElseThrow(() -> new NotFoundException("Soumission introuvable"));
    }

    /** Every submission of every student, in no particular order. */
    List<Submission> findAll();

    /** Every submission of this student, in no particular order. */
    List<Submission> findByStudent(long studentId);

    /** Records the points and the feedback of the teacher and the moment of the grading. */
    void saveGrade(long id, double points, String feedback, LocalDateTime gradedAt);
}
