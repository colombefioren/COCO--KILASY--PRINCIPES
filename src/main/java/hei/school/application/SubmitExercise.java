package hei.school.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;
import hei.school.domain.SubmissionWindow;

/**
 * A student submits an exercise: code, a link to a GitHub repository, or both. One submission per student and
 * per exercise. A timed exercise must have been started and must not be over.
 */
@Service
public class SubmitExercise {

    private static final String GITHUB_URL_PREFIX = "https://github.com/";

    /** What the student is told: the submission was saved, and whether it is late. */
    public record Receipt(long submissionId, LocalDateTime submittedAt, boolean late) {
    }

    private final ExerciseRepository exercises;
    private final StudentRepository students;
    private final SubmissionRepository submissions;
    private final ExerciseStartRepository starts;
    private final Clock clock;

    public SubmitExercise(ExerciseRepository exercises, StudentRepository students, SubmissionRepository submissions,
                          ExerciseStartRepository starts, Clock clock) {
        this.exercises = exercises;
        this.students = students;
        this.submissions = submissions;
        this.starts = starts;
        this.clock = clock;
    }

    public Receipt submit(long exerciseId, long studentId, String content, String repoUrl) {
        requireCodeOrGithubLink(content, repoUrl);
        Exercise exercise = exercises.findById(exerciseId)
                .orElseThrow(() -> new NotFoundException("Exercice introuvable"));
        students.findById(studentId).orElseThrow(() -> new NotFoundException("Étudiant introuvable"));
        if (submissions.existsFor(exerciseId, studentId)) {
            throw new ConflictException("Cet étudiant a déjà soumis cet exercice");
        }

        SubmissionWindow window = exercise.window();
        LocalDateTime now = LocalDateTime.now(clock);
        if (window.isTimed()) {
            requireStartedAndNotOver(exerciseId, studentId, window, now);
        }

        long id = submissions.save(exerciseId, studentId, content, repoUrl, now);
        return new Receipt(id, now, window.isLate(now));
    }

    private void requireStartedAndNotOver(long exerciseId, long studentId, SubmissionWindow window, LocalDateTime now) {
        Optional<LocalDateTime> startedAt = starts.find(exerciseId, studentId);
        if (startedAt.isEmpty()) {
            throw new UnprocessableException("Cet exercice est minuté : démarrez-le avec POST /exercises/"
                    + exerciseId + "/start avant de soumettre");
        }
        if (window.isTimeOver(startedAt.get(), now)) {
            throw new UnprocessableException("Temps écoulé : l'exercice durait " + window.durationMinutes()
                    + " minutes et a été démarré à " + startedAt.get());
        }
    }

    private static void requireCodeOrGithubLink(String content, String repoUrl) {
        boolean hasCode = content != null && !content.isBlank();
        boolean hasLink = repoUrl != null && !repoUrl.isBlank();
        if (!hasCode && !hasLink) {
            throw new InvalidInputException("Il faut du code ou un lien vers un dépôt GitHub");
        }
        if (hasLink && !repoUrl.startsWith(GITHUB_URL_PREFIX)) {
            throw new InvalidInputException("Le lien doit pointer vers GitHub");
        }
    }
}
