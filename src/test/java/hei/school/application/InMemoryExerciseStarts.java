package hei.school.application;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A test double of the exercise start port. */
class InMemoryExerciseStarts implements ExerciseStartRepository {

    private final Map<List<Long>, LocalDateTime> startedAt = new HashMap<>();

    @Override
    public Optional<LocalDateTime> find(long exerciseId, long studentId) {
        return Optional.ofNullable(startedAt.get(List.of(exerciseId, studentId)));
    }

    @Override
    public void save(long exerciseId, long studentId, LocalDateTime when) {
        startedAt.put(List.of(exerciseId, studentId), when);
    }
}
