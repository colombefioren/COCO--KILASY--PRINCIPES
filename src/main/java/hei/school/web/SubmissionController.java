package hei.school.web;

import java.util.HashMap;
import java.util.Map;

import hei.school.application.GradeSubmission;
import hei.school.application.SubmitExercise;
import hei.school.application.ViewSubmission;
import hei.school.domain.Submission;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SubmissionController {

    @Autowired
    private SubmitExercise submitExercise;

    @Autowired
    private GradeSubmission gradeSubmission;

    @Autowired
    private ViewSubmission viewSubmission;

    @PostMapping("/exercises/{id}/submissions")
    public ResponseEntity<?> submit(@PathVariable long id, @RequestBody Map<String, Object> body) {
        if (body.get("studentId") == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "studentId est obligatoire"));
        }
        long studentId = ((Number) body.get("studentId")).longValue();

        SubmitExercise.Receipt receipt = submitExercise.submit(id, studentId,
                (String) body.get("content"), (String) body.get("repoUrl"));

        Map<String, Object> result = new HashMap<>();
        result.put("id", receipt.submissionId());
        result.put("submittedAt", receipt.submittedAt());
        result.put("late", receipt.late());
        result.put("message", receipt.late() ? "Soumission enregistrée, mais en retard" : "Soumission enregistrée");
        return ResponseEntity.status(201).body(result);
    }

    @GetMapping("/submissions/{id}")
    public ResponseEntity<?> get(@PathVariable long id) {
        ViewSubmission.View view = viewSubmission.view(id);
        Submission submission = view.submission();

        Map<String, Object> result = new HashMap<>();
        result.put("id", submission.id());
        result.put("exercise", view.exerciseTitle());
        result.put("studentId", submission.studentId());
        result.put("content", submission.content());
        result.put("repoUrl", submission.repoUrl());
        result.put("submittedAt", submission.submittedAt());
        result.put("late", view.late());
        if (submission.isGraded()) {
            result.put("rawPoints", submission.rawPoints().doubleValue());
            result.put("grade", view.grade().orElseThrow().doubleValue());
            result.put("feedback", submission.feedback());
        }
        return ResponseEntity.ok(result);
    }

    @PutMapping("/submissions/{id}/grade")
    public ResponseEntity<?> grade(@PathVariable long id, @RequestBody Map<String, Object> body) {
        if (body.get("points") == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "points est obligatoire"));
        }
        double points = ((Number) body.get("points")).doubleValue();

        GradeSubmission.Graded graded = gradeSubmission.grade(id, points, (String) body.get("feedback"));

        Map<String, Object> result = new HashMap<>();
        result.put("id", graded.submissionId());
        result.put("rawPoints", graded.rawPoints());
        result.put("maxPoints", graded.maxPoints());
        result.put("grade", graded.grade());
        result.put("late", graded.late());
        result.put("feedback", graded.feedback());
        return ResponseEntity.ok(result);
    }
}
