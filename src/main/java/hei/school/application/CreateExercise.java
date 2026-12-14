package hei.school.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;

/** A teacher publishes an exercise. It needs a title and a deadline, a duration, or both. */
@Service
public class CreateExercise {

    private static final double DEFAULT_MAX_POINTS = 20;
    // TODO: use the logged-in teacher once authentication exists
    private static final long DEFAULT_TEACHER_ID = 1;

    /**
     * What the teacher typed. The deadline is the text "YYYY-MM-DD" as received. A value left out is null,
     * the scale and the teacher then take their default.
     */
    public record Draft(String title, String description, String deadline, Integer durationMinutes,
                        Double maxPoints, Long teacherId) {
    }

    private final ExerciseRepository exercises;
    private final Clock clock;

    public CreateExercise(ExerciseRepository exercises, Clock clock) {
        this.exercises = exercises;
        this.clock = clock;
    }

    public Exercise create(Draft draft) {
        requireTitle(draft.title());
        requireDeadlineOrDuration(draft);
        LocalDate deadline = draft.deadline() == null ? null : futureDeadline(draft.deadline());
        requirePositiveDuration(draft.durationMinutes());
        double maxPoints = positiveScale(draft.maxPoints());
        long teacherId = draft.teacherId() == null ? DEFAULT_TEACHER_ID : draft.teacherId();

        long id = exercises.create(teacherId, draft.title(), draft.description(), maxPoints, deadline,
                draft.durationMinutes());
        return new Exercise(id, teacherId, draft.title(), draft.description(), maxPoints, deadline,
                draft.durationMinutes());
    }

    private static void requireTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new InvalidInputException("Le titre est obligatoire");
        }
    }

    private static void requireDeadlineOrDuration(Draft draft) {
        if (draft.deadline() == null && draft.durationMinutes() == null) {
            throw new InvalidInputException("Il faut une échéance (format AAAA-MM-JJ), une durée en minutes, ou les deux");
        }
    }

    private static void requirePositiveDuration(Integer durationMinutes) {
        if (durationMinutes != null && durationMinutes <= 0) {
            throw new InvalidInputException("La durée doit être positive");
        }
    }

    /** The scale given, or the default one when none was given. */
    private static double positiveScale(Double maxPoints) {
        double scale = maxPoints == null ? DEFAULT_MAX_POINTS : maxPoints;
        if (scale <= 0) {
            throw new InvalidInputException("Le barème doit être positif");
        }
        return scale;
    }

    private LocalDate futureDeadline(String text) {
        LocalDate deadline;
        try {
            deadline = LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new InvalidInputException("L'échéance doit être au format AAAA-MM-JJ");
        }
        if (deadline.isBefore(LocalDate.now(clock))) {
            throw new InvalidInputException("L'échéance doit être dans le futur");
        }
        return deadline;
    }
}
