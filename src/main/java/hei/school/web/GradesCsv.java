package hei.school.web;

import java.sql.Timestamp;
import java.util.List;
import java.util.Objects;

import hei.school.application.ExportGrades.Row;
import hei.school.domain.Exercise;
import hei.school.domain.Student;

/**
 * The format wanted by the registrar's office: opened in Excel, so a semicolon separator and a decimal comma.
 * This is the only place that knows it.
 */
final class GradesCsv {

    private static final String HEADER =
            "reference;etudiant;email;promotion;exercice;echeance;soumis_le;en_retard;note_sur_20\n";

    private GradesCsv() {
    }

    static String of(List<Row> rows) {
        StringBuilder csv = new StringBuilder(HEADER);
        rows.forEach(row -> csv.append(lineOf(row)));
        return csv.toString();
    }

    private static String lineOf(Row row) {
        Student student = row.student();
        Exercise exercise = row.exercise();
        String grade = row.grade().map(value -> value.toPlainString().replace('.', ',')).orElse("");
        // java.sql.Timestamp prints the date as the first version of the export did: 2026-11-09 18:00:00.0
        Timestamp submittedAt = Timestamp.valueOf(row.submission().submittedAt());
        return String.join(";", student.reference(), student.fullName(), student.email(), student.cohort(),
                exercise.title(), Objects.toString(exercise.deadline(), ""), submittedAt.toString(),
                row.late() ? "oui" : "non", grade) + "\n";
    }
}
