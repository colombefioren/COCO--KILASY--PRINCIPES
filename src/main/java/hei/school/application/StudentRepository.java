package hei.school.application;

import java.util.List;
import java.util.Optional;

import hei.school.domain.Student;

/** Port: how the application finds students. */
public interface StudentRepository {

    /** Every student, ordered by name. */
    List<Student> findAll();

    Optional<Student> findById(long id);

    /** The student, or a refused request when it does not exist. */
    default Student getById(long id) {
        return findById(id).orElseThrow(() -> new NotFoundException("Étudiant introuvable"));
    }

    /** Refuses the request when the student does not exist. */
    default void requireExisting(long id) {
        getById(id);
    }
}
