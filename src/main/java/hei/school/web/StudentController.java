package hei.school.web;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.StudentRepository;
import hei.school.application.ViewTranscript;

@RestController
public class StudentController {

    @Autowired
    private StudentRepository students;

    @Autowired
    private ViewTranscript viewTranscript;

    @GetMapping("/students")
    public List<StudentJson> list() {
        return students.findAll().stream().map(StudentJson::of).toList();
    }

    @GetMapping("/students/{id}/transcript")
    public Map<String, Object> transcript(@PathVariable long id) {
        return TranscriptJson.of(viewTranscript.of(id));
    }
}
