package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** GET /exports/grades.csv: the export for the registrar's office (semicolons, opened in Excel). */
class GradesCsvExportApiTest extends ApiTest {

    private List<String> lines() {
        return get("/exports/grades.csv").body().lines().toList();
    }

    @Test
    void theExportIsADownloadableCsvFile() {
        Response answer = get("/exports/grades.csv");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.header("Content-Type")).isEqualTo("text/csv;charset=UTF-8");
        assertThat(answer.header("Content-Disposition")).isEqualTo("attachment; filename=\"notes-kilasy.csv\"");
    }

    @Test
    void theFirstLineNamesTheColumns() {
        assertThat(lines().get(0))
                .isEqualTo("reference;etudiant;email;promotion;exercice;echeance;soumis_le;en_retard;note_sur_20");
    }

    @Test
    void thereIsOneLineForEachOfTheTwelveDemoSubmissions() {
        assertThat(lines()).hasSize(1 + 12);
    }

    @Test
    void theLinesAreOrderedByStudentNameThenByDeadline() {
        List<String> lines = lines();

        assertThat(lines.get(1)).startsWith("STD24001;Alice;").contains(";Tri à bulles;");
        assertThat(lines.get(2)).startsWith("STD24001;Alice;").contains(";Pile et file;");
        assertThat(lines.get(3)).startsWith("STD24001;Alice;").contains(";Requêtes SQL avec jointures;");
        assertThat(lines.get(4)).startsWith("STD24002;Bob;");
        assertThat(lines.get(lines.size() - 1)).startsWith("STD24006;Felix;");
    }

    @Test
    void aGradedSubmissionOnTimeShowsItsGradeOutOf20WithADecimalComma() {
        assertThat(lines()).contains(
                "STD24001;Alice;alice@etu.kilasy.test;L3-A;Tri à bulles;2026-11-10;2026-11-09 18:00:00.0;non;16,0");
    }

    @Test
    void aLateSubmissionIsFlaggedAndShowsTheGradeAfterThePenalty() {
        assertThat(lines()).contains(
                "STD24002;Bob;bob@etu.kilasy.test;L3-A;Tri à bulles;2026-11-10;2026-11-11 02:00:00.0;oui;14,4");
    }

    @Test
    void theGradeIsRoundedHalfUpToOneDecimal() {
        // 27.5 out of 40 is 13.75 out of 20
        assertThat(lines()).contains(
                "STD24005;Emma;emma@etu.kilasy.test;L3-B;Requêtes SQL avec jointures;2026-11-17;2026-11-17 18:30:00.0;non;13,8");
    }

    @Test
    void aSubmissionNotGradedYetHasAnEmptyGrade() {
        assertThat(lines()).contains(
                "STD24002;Bob;bob@etu.kilasy.test;L3-A;Pile et file;2026-11-14;2026-11-15 08:40:00.0;oui;");
    }

    @Test
    void anExerciseWithoutDeadlineHasAnEmptyDeadlineColumn() {
        long timed = insertExercise("Minuté", 20, null, 60);
        jdbc.update("INSERT INTO submission (exercise_id, student_id, content, submitted_at, raw_points) "
                + "VALUES (?, 1, 'code', '2026-12-01 10:00:00', 10)", timed);

        assertThat(lines()).contains("STD24001;Alice;alice@etu.kilasy.test;L3-A;Minuté;;2026-12-01 10:00:00.0;non;10,0");
    }

    @Test
    void theSameGradeIsShownByTheExportTheTranscriptAndTheSubmissionDetail() {
        // The three computations once disagreed (13.8, 13.9 and 13.7 in the first Kilasy exercise)
        put("/submissions/2/grade", "{\"points\": 15.5}");

        String exported = lines().stream()
                .filter(line -> line.startsWith("STD24002;Bob;") && line.contains(";Tri à bulles;"))
                .findFirst().orElseThrow();
        double fromExport = Double.parseDouble(exported.substring(exported.lastIndexOf(';') + 1).replace(',', '.'));
        double fromDetail = get("/submissions/2").<Double>json("$.grade");
        double fromTranscript = ((Number) get("/students/2/transcript")
                .<List<java.util.Map<String, Object>>>json("$.exercises[?(@.exercise == 'Tri à bulles')]")
                .get(0).get("grade")).doubleValue();

        assertThat(fromExport).isEqualTo(fromDetail).isEqualTo(fromTranscript);
    }
}
