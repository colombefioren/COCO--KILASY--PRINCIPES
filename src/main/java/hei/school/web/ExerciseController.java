package hei.school.web;

import static hei.school.web.RequestChecks.required;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private final ExerciseRepository exercises;
    private final CreateExercise createExercise;
    private final StartExercise startExercise;

    public ExerciseController(ExerciseRepository exercises, CreateExercise createExercise,
                              StartExercise startExercise) {
        this.exercises = exercises;
        this.createExercise = createExercise;
        this.startExercise = startExercise;
    }

    @GetMapping("/exercises")
    public List<ExerciseJson> list() {
        return exercises.findAll().stream().map(ExerciseJson::of).toList();
    }

    @GetMapping("/exercises/{id}")
    public ExerciseJson get(@PathVariable long id) {
        return ExerciseJson.of(exercises.getById(id));
    }

    @PostMapping("/exercises")
    public ResponseEntity<ExerciseCreatedJson> create(@RequestBody CreateExerciseRequest request) {
        Exercise created = createExercise.create(request.toDraft());

        log.info("Nouvel exercice créé : {} (id {})", created.title(), created.id());
        return ResponseEntity.status(201).body(ExerciseCreatedJson.of(created));
    }

    @PostMapping("/exercises/{id}/start")
    public ResponseEntity<ExerciseStartedJson> start(@PathVariable long id, @RequestBody StartRequest request) {
        StartExercise.Started started = startExercise.start(id, required(request.studentId(), "studentId"));

        return ResponseEntity.status(started.firstStart() ? 201 : 200).body(ExerciseStartedJson.of(started));
    }
}
