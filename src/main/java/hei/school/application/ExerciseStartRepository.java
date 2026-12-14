package hei.school.application;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

/** Port: when a student started the countdown of a timed exercise. */
public interface ExerciseStartRepository {

    Optional<LocalDateTime> find(long exerciseId, long studentId);

    /** When this student started each timed exercise he started, by exercise id. */
    Map<Long, LocalDateTime> findByStudent(long studentId);

    void save(long exerciseId, long studentId, LocalDateTime startedAt);
}
