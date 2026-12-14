package hei.school.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import hei.school.application.ExportGrades;

/**
 * Grades export for the registrar's office (opened in Excel, semicolon separator).
 */
@RestController
public class GradesExportController {

    private final ExportGrades exportGrades;

    public GradesExportController(ExportGrades exportGrades) {
        this.exportGrades = exportGrades;
    }

    @GetMapping("/exports/grades.csv")
    public ResponseEntity<String> export() {
        return ResponseEntity.ok()
                .header("Content-Type", "text/csv; charset=UTF-8")
                .header("Content-Disposition", "attachment; filename=\"notes-kilasy.csv\"")
                .body(GradesCsv.of(exportGrades.rows()));
    }
}
