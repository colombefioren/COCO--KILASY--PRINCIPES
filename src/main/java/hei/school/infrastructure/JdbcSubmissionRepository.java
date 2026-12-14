package hei.school.infrastructure;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import hei.school.application.SubmissionRepository;

/** Adapter: PostgreSQL through JDBC. The only place that knows the columns of the submission table. */
@Repository
public class JdbcSubmissionRepository implements SubmissionRepository {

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
        return jdbcTemplate.queryForObject(
                "INSERT INTO submission (exercise_id, student_id, content, repo_url, submitted_at) "
                        + "VALUES (?, ?, ?, ?, ?) RETURNING id",
                Long.class, exerciseId, studentId, content, repoUrl, Timestamp.valueOf(submittedAt));
    }
}
