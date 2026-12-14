package hei.school.application;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
        List<Student> orderedStudents = students.findAll();
        List<Exercise> orderedExercises = exercises.findAll();
        Map<Long, Student> studentById = new HashMap<>();
        Map<Long, Integer> studentRank = new HashMap<>();
        for (int i = 0; i < orderedStudents.size(); i++) {
            studentById.put(orderedStudents.get(i).id(), orderedStudents.get(i));
            studentRank.put(orderedStudents.get(i).id(), i);
        }
        Map<Long, Exercise> exerciseById = new HashMap<>();
        Map<Long, Integer> exerciseRank = new HashMap<>();
        for (int i = 0; i < orderedExercises.size(); i++) {
            exerciseById.put(orderedExercises.get(i).id(), orderedExercises.get(i));
            exerciseRank.put(orderedExercises.get(i).id(), i);
        }

        return submissions.findAll().stream()
                .sorted(Comparator.<Submission>comparingInt(s -> studentRank.get(s.studentId()))
                        .thenComparingInt(s -> exerciseRank.get(s.exerciseId())))
                .map(s -> rowOf(s, studentById.get(s.studentId()), exerciseById.get(s.exerciseId())))
                .toList();
    }

    private static Row rowOf(Submission submission, Student student, Exercise exercise) {
        Optional<BigDecimal> grade = submission.isGraded()
                ? Optional.of(submission.penalizedGrade(exercise))
                : Optional.empty();
        return new Row(student, exercise, submission, submission.isLate(exercise), grade);
    }
}
