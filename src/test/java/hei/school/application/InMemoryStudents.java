package hei.school.application;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import hei.school.domain.Student;

/** A test double of the student port. */
class InMemoryStudents implements StudentRepository {

    private final Map<Long, Student> byId = new LinkedHashMap<>();
    private long lastId = 0;

    Student add(String fullName) {
        long id = ++lastId;
        Student student = new Student(id, "STD" + id, fullName, fullName.toLowerCase() + "@kilasy.test",
                "+261 34 00 000 0" + id, "L3-A");
        byId.put(id, student);
        return student;
    }

    @Override
    public List<Student> findAll() {
        List<Student> all = new ArrayList<>(byId.values());
        all.sort(Comparator.comparing(Student::fullName));
        return all;
    }

    @Override
    public Optional<Student> findById(long id) {
        return Optional.ofNullable(byId.get(id));
    }
}
