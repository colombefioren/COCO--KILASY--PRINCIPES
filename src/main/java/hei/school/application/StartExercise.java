package hei.school.application;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;

/** A student starts the countdown of a timed exercise. Starting again keeps the first start. */
@Service
public class StartExercise {

    /** What the student is told: when the countdown began and when it ends. */
    public record Started(boolean firstStart, long exerciseId, long studentId, LocalDateTime startedAt,
                          int durationMinutes, LocalDateTime endsAt) {
    }

    private final ExerciseRepository exercises;
    private final StudentRepository students;

    public StartExercise(ExerciseRepository exercises, StudentRepository students) {
        this.exercises = exercises;
        this.students = students;
    }

    public Started start(long exerciseId, long studentId) {
        Exercise exercise = exercises.findById(exerciseId)
                .orElseThrow(() -> new NotFoundException("Exercice introuvable"));
        if (!exercise.window().isTimed()) {
            throw new InvalidInputException("Cet exercice n'est pas minuté");
        }
        students.findById(studentId).orElseThrow(() -> new NotFoundException("Étudiant introuvable"));

        Optional<LocalDateTime> alreadyStarted = exercises.findStart(exerciseId, studentId);
        LocalDateTime startedAt = alreadyStarted.orElseGet(LocalDateTime::now);
        if (alreadyStarted.isEmpty()) {
            exercises.start(exerciseId, studentId, startedAt);
        }
        return new Started(alreadyStarted.isEmpty(), exerciseId, studentId, startedAt,
                exercise.durationMinutes(), exercise.window().endsAt(startedAt));
    }
}
