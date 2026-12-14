package hei.school;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.StudentRepository;
import hei.school.domain.Student;

@RestController
public class StudentController {

    @Autowired
    private StudentRepository students;

    @Autowired
    private GradeReport gradeReport;

    @GetMapping("/students")
    public List<Map<String, Object>> list() {
        return students.findAll().stream().map(StudentController::toJson).toList();
    }

    @GetMapping("/students/{id}/transcript")
    public ResponseEntity<?> transcript(@PathVariable long id) {
        Map<String, Object> report = gradeReport.build(id);
        if (report == null) {
            return ResponseEntity.status(404).body(Map.of("error", "Étudiant introuvable"));
        }
        return ResponseEntity.ok(report);
    }

    /** The public shape of a student: the column names of the first version of the API. */
    private static Map<String, Object> toJson(Student student) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", student.id());
        json.put("reference", student.reference());
        json.put("full_name", student.fullName());
        json.put("email", student.email());
        json.put("phone", student.phone());
        json.put("cohort", student.cohort());
        return json;
    }
}
