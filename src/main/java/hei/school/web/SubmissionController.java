package hei.school.web;

import static hei.school.web.RequestChecks.required;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.GradeSubmission;
import hei.school.application.SubmitExercise;
import hei.school.application.ViewSubmission;

@RestController
public class SubmissionController {

    private final SubmitExercise submitExercise;
    private final GradeSubmission gradeSubmission;
    private final ViewSubmission viewSubmission;

    public SubmissionController(SubmitExercise submitExercise, GradeSubmission gradeSubmission,
                                ViewSubmission viewSubmission) {
        this.submitExercise = submitExercise;
        this.gradeSubmission = gradeSubmission;
        this.viewSubmission = viewSubmission;
    }

    @PostMapping("/exercises/{id}/submissions")
    public ResponseEntity<SubmissionReceivedJson> submit(@PathVariable long id, @RequestBody SubmitRequest request) {
        long studentId = required(request.studentId(), "studentId");

        SubmitExercise.Receipt receipt = submitExercise.submit(id, studentId, request.content(), request.repoUrl());

        return ResponseEntity.status(201).body(SubmissionReceivedJson.of(receipt));
    }

    @GetMapping("/submissions/{id}")
    public SubmissionDetailJson get(@PathVariable long id) {
        return SubmissionDetailJson.of(viewSubmission.view(id));
    }

    @PutMapping("/submissions/{id}/grade")
    public SubmissionGradedJson grade(@PathVariable long id, @RequestBody GradeRequest request) {
        double points = required(request.points(), "points");

        return SubmissionGradedJson.of(gradeSubmission.grade(id, points, request.feedback()));
    }
}
