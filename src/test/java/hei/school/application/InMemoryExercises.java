package hei.school.application;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import hei.school.domain.Exercise;

/** A test double of the exercise port: no database, the exercises live in a map. */
class InMemoryExercises implements ExerciseRepository {

    private final Map<Long, Exercise> byId = new LinkedHashMap<>();
    private long lastId = 0;

    Exercise add(String title, double maxPoints, LocalDate deadline, Integer durationMinutes) {
        long id = ++lastId;
        Exercise exercise = new Exercise(id, 1L, title, null, maxPoints, deadline, durationMinutes);
        byId.put(id, exercise);
        return exercise;
    }

    @Override
    public List<Exercise> findAll() {
        List<Exercise> all = new ArrayList<>(byId.values());
        all.sort(Comparator.comparing(Exercise::deadline, Comparator.nullsLast(Comparator.naturalOrder())));
        return all;
    }

    @Override
    public Optional<Exercise> findById(long id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public long create(long teacherId, String title, String description, double maxPoints,
                       LocalDate deadline, Integer durationMinutes) {
        long id = ++lastId;
        byId.put(id, new Exercise(id, teacherId, title, description, maxPoints, deadline, durationMinutes));
        return id;
    }
}
