package hei.school.web;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.CreateExercise;
import hei.school.application.ExerciseRepository;
import hei.school.application.StartExercise;
import hei.school.domain.Exercise;

@RestController
public class ExerciseController {

    private static final Logger log = LoggerFactory.getLogger(ExerciseController.class);

    @Autowired
    private ExerciseRepository exercises;

    @Autowired
    private CreateExercise createExercise;

    @Autowired
    private StartExercise startExercise;

    @GetMapping("/exercises")
    public List<Exercise> list() {
        return exercises.findAll();
    }

    @GetMapping("/exercises/{id}")
    public ResponseEntity<?> get(@PathVariable long id) {
        Optional<Exercise> found = exercises.findById(id);
        if (found.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "Exercice introuvable"));
        }
        return ResponseEntity.ok(found.get());
    }

    @PostMapping("/exercises")
    public ResponseEntity<?> create(@RequestBody Map<String, Object> body) {
        Exercise created = createExercise.create(new CreateExercise.Draft(
                (String) body.get("title"),
                (String) body.get("description"),
                body.get("deadline") == null ? null : body.get("deadline").toString(),
                body.get("durationMinutes") == null ? null : ((Number) body.get("durationMinutes")).intValue(),
                body.get("maxPoints") == null ? null : ((Number) body.get("maxPoints")).doubleValue(),
                body.get("teacherId") == null ? null : ((Number) body.get("teacherId")).longValue()));

        Map<String, Object> result = new HashMap<>();
        result.put("id", created.id());
        result.put("title", created.title());
        result.put("maxPoints", created.maxPoints());
        result.put("deadline", created.deadline());
        result.put("durationMinutes", created.durationMinutes());
        log.info("Nouvel exercice créé : {} (id {})", created.title(), created.id());
        return ResponseEntity.status(201).body(result);
    }

    @PostMapping("/exercises/{id}/start")
    public ResponseEntity<?> start(@PathVariable long id, @RequestBody Map<String, Object> body) {
        if (body.get("studentId") == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "studentId est obligatoire"));
        }
        long studentId = ((Number) body.get("studentId")).longValue();

        StartExercise.Started started = startExercise.start(id, studentId);

        Map<String, Object> result = new HashMap<>();
        result.put("exerciseId", started.exerciseId());
        result.put("studentId", started.studentId());
        result.put("startedAt", started.startedAt());
        result.put("durationMinutes", started.durationMinutes());
        result.put("endsAt", started.endsAt());
        return ResponseEntity.status(started.firstStart() ? 201 : 200).body(result);
    }
}
