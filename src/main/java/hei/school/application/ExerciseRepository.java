package hei.school.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import hei.school.domain.Exercise;

/** Port: how the application reads and creates exercises. */
public interface ExerciseRepository {

    List<Exercise> findAll();

    Optional<Exercise> findById(long id);

    long create(long teacherId, String title, String description, double maxPoints,
                LocalDate deadline, Integer durationMinutes);
}
