package hei.school.infrastructure;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import hei.school.application.ConflictException;
import hei.school.application.SubmissionRepository;
import hei.school.domain.Submission;

/** Adapter: PostgreSQL through JDBC. The only place that knows the columns of the submission table. */
@Repository
public class JdbcSubmissionRepository implements SubmissionRepository {

    private static final RowMapper<Submission> MAPPER = (rs, i) -> new Submission(
            rs.getLong("id"),
            rs.getLong("exercise_id"),
            rs.getLong("student_id"),
            rs.getString("content"),
            rs.getString("repo_url"),
            rs.getTimestamp("submitted_at").toLocalDateTime(),
            rs.getBigDecimal("raw_points"),
            rs.getString("feedback"));

    private final JdbcTemplate jdbcTemplate;

    public JdbcSubmissionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean existsFor(long exerciseId, long studentId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM submission WHERE exercise_id = ? AND student_id = ?",
                Integer.class, exerciseId, studentId);
        return count != null && count > 0;
    }

    @Override
    public long save(long exerciseId, long studentId, String content, String repoUrl, LocalDateTime submittedAt) {
        try {
            return jdbcTemplate.queryForObject(
                    "INSERT INTO submission (exercise_id, student_id, content, repo_url, submitted_at) "
                            + "VALUES (?, ?, ?, ?, ?) RETURNING id",
                    Long.class, exerciseId, studentId, content, repoUrl, Timestamp.valueOf(submittedAt));
        } catch (DuplicateKeyException e) {
            throw new ConflictException("Cet étudiant a déjà soumis cet exercice");
        }
    }

    @Override
    public Optional<Submission> findById(long id) {
        return jdbcTemplate.query("SELECT * FROM submission WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<Submission> findAll() {
        return jdbcTemplate.query("SELECT * FROM submission", MAPPER);
    }

    @Override
    public List<Submission> findByStudent(long studentId) {
        return jdbcTemplate.query("SELECT * FROM submission WHERE student_id = ?", MAPPER, studentId);
    }

    @Override
    public void saveGrade(long id, double points, String feedback, LocalDateTime gradedAt) {
        jdbcTemplate.update("UPDATE submission SET raw_points = ?, feedback = ?, graded_at = ? WHERE id = ?",
                points, feedback, Timestamp.valueOf(gradedAt), id);
    }
}
