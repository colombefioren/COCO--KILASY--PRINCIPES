package hei.school.application;

import java.time.Clock;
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
    private final ExerciseStartRepository starts;
    private final Clock clock;

    public StartExercise(ExerciseRepository exercises, StudentRepository students, ExerciseStartRepository starts,
                         Clock clock) {
        this.exercises = exercises;
        this.students = students;
        this.starts = starts;
        this.clock = clock;
    }

    public Started start(long exerciseId, long studentId) {
        Exercise exercise = exercises.findById(exerciseId)
                .orElseThrow(() -> new NotFoundException("Exercice introuvable"));
        if (!exercise.window().isTimed()) {
            throw new InvalidInputException("Cet exercice n'est pas minuté");
        }
        students.findById(studentId).orElseThrow(() -> new NotFoundException("Étudiant introuvable"));

        Optional<LocalDateTime> alreadyStarted = starts.find(exerciseId, studentId);
        LocalDateTime startedAt = alreadyStarted.orElseGet(() -> LocalDateTime.now(clock));
        if (alreadyStarted.isEmpty()) {
            starts.save(exerciseId, studentId, startedAt);
        }
        return new Started(alreadyStarted.isEmpty(), exerciseId, studentId, startedAt,
                exercise.durationMinutes(), exercise.window().endsAt(startedAt));
    }
}
