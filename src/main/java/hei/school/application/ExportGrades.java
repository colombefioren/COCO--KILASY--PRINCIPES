package hei.school.application;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToLongFunction;

import org.springframework.stereotype.Service;

import hei.school.domain.Exercise;
import hei.school.domain.Student;
import hei.school.domain.Submission;

/** Every submission of Kilasy with its student, its exercise and its grade, for the registrar's office. */
@Service
public class ExportGrades {

    /** One submission. The grade is empty until the submission is graded. */
    public record Row(Student student, Exercise exercise, Submission submission, boolean late,
                      Optional<BigDecimal> grade) {
    }

    private final StudentRepository students;
    private final ExerciseRepository exercises;
    private final SubmissionRepository submissions;

    public ExportGrades(StudentRepository students, ExerciseRepository exercises, SubmissionRepository submissions) {
        this.students = students;
        this.exercises = exercises;
        this.submissions = submissions;
    }

    /** The rows ordered by student name, then by deadline of the exercise. */
    public List<Row> rows() {
        Map<Long, Student> studentById = indexById(students.findAll(), Student::id);
        Map<Long, Exercise> exerciseById = indexById(exercises.findAll(), Exercise::id);
        Map<Long, Integer> studentRank = positionsOf(studentById);
        Map<Long, Integer> exerciseRank = positionsOf(exerciseById);

        return submissions.findAll().stream()
                .sorted(Comparator.<Submission>comparingInt(s -> studentRank.get(s.studentId()))
                        .thenComparingInt(s -> exerciseRank.get(s.exerciseId())))
                .map(s -> rowOf(s, studentById.get(s.studentId()), exerciseById.get(s.exerciseId())))
                .toList();
    }

    /** The items by id, in the order they come, which is the order the database gave. */
    private static <T> Map<Long, T> indexById(List<T> items, ToLongFunction<T> idOf) {
        Map<Long, T> byId = new LinkedHashMap<>();
        items.forEach(item -> byId.put(idOf.applyAsLong(item), item));
        return byId;
    }

    /** Where each id comes in the order of the map: 0 for the first, 1 for the second... */
    private static Map<Long, Integer> positionsOf(Map<Long, ?> orderedById) {
        Map<Long, Integer> positions = new HashMap<>();
        orderedById.keySet().forEach(id -> positions.put(id, positions.size()));
        return positions;
    }

    private static Row rowOf(Submission submission, Student student, Exercise exercise) {
        Optional<BigDecimal> grade = submission.isGraded()
                ? Optional.of(submission.penalizedGrade(exercise))
                : Optional.empty();
        return new Row(student, exercise, submission, submission.isLate(exercise), grade);
    }
}
