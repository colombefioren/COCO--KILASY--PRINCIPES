package hei.school.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.StudentRepository;
import hei.school.application.ViewTranscript;
import hei.school.domain.Student;

@RestController
public class StudentController {

    @Autowired
    private StudentRepository students;

    @Autowired
    private ViewTranscript viewTranscript;

    @GetMapping("/students")
    public List<Map<String, Object>> list() {
        return students.findAll().stream().map(StudentController::toJson).toList();
    }

    @GetMapping("/students/{id}/transcript")
    public Map<String, Object> transcript(@PathVariable long id) {
        return TranscriptJson.of(viewTranscript.of(id));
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
