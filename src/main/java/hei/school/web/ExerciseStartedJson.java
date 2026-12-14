package hei.school.web;

import java.time.LocalDateTime;

import hei.school.application.StartExercise;

/** The answer to the start of a timed exercise. */
record ExerciseStartedJson(long exerciseId, long studentId, LocalDateTime startedAt, int durationMinutes,
                           LocalDateTime endsAt) {

    static ExerciseStartedJson of(StartExercise.Started started) {
        return new ExerciseStartedJson(started.exerciseId(), started.studentId(), started.startedAt(),
                started.durationMinutes(), started.endsAt());
    }
}
