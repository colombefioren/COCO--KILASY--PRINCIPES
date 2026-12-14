package hei.school.web;

import java.time.LocalDate;

import hei.school.domain.Exercise;

/** The answer to the creation of an exercise. */
record ExerciseCreatedJson(Long id, String title, double maxPoints, LocalDate deadline, Integer durationMinutes) {

    static ExerciseCreatedJson of(Exercise exercise) {
        return new ExerciseCreatedJson(exercise.id(), exercise.title(), exercise.maxPoints(), exercise.deadline(),
                exercise.durationMinutes());
    }
}
