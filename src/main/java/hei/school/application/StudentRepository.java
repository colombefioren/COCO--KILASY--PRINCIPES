package hei.school.application;

import java.util.List;
import java.util.Optional;

import hei.school.domain.Student;

/** Port: how the application finds students. */
public interface StudentRepository {

    /** Every student, ordered by name. */
    List<Student> findAll();

    Optional<Student> findById(long id);
}
