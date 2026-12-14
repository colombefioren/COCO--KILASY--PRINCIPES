package hei.school.web;

import java.time.LocalDate;

import hei.school.domain.Exercise;

/** The public shape of an exercise, so that a rename in the domain does not change the API. */
record ExerciseJson(Long id, Long teacherId, String title, String description, double maxPoints,
                    LocalDate deadline, Integer durationMinutes) {

    static ExerciseJson of(Exercise exercise) {
        return new ExerciseJson(exercise.id(), exercise.teacherId(), exercise.title(), exercise.description(),
                exercise.maxPoints(), exercise.deadline(), exercise.durationMinutes());
    }
}
