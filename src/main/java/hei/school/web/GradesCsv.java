package hei.school.web;

import java.sql.Timestamp;
import java.util.List;

import hei.school.application.ExportGrades.Row;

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
        for (Row row : rows) {
            csv.append(row.student().reference()).append(';')
                    .append(row.student().fullName()).append(';')
                    .append(row.student().email()).append(';')
                    .append(row.student().cohort()).append(';')
                    .append(row.exercise().title()).append(';')
                    .append(row.exercise().window().hasDeadline() ? row.exercise().deadline() : "").append(';')
                    .append(Timestamp.valueOf(row.submission().submittedAt())).append(';')
                    .append(row.late() ? "oui" : "non").append(';')
                    .append(row.grade().map(grade -> grade.toPlainString().replace('.', ',')).orElse("")).append('\n');
        }
        return csv.toString();
    }
}
