package hei.school.infrastructure;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import hei.school.application.ConflictException;
import hei.school.application.ExerciseStartRepository;

/** Adapter: PostgreSQL through JDBC. The only place that knows the exercise_start table. */
@Repository
public class JdbcExerciseStartRepository implements ExerciseStartRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcExerciseStartRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<LocalDateTime> find(long exerciseId, long studentId) {
        return jdbcTemplate.query("SELECT started_at FROM exercise_start WHERE exercise_id = ? AND student_id = ?",
                (rs, i) -> rs.getTimestamp("started_at").toLocalDateTime(), exerciseId, studentId).stream().findFirst();
    }

    @Override
    public Map<Long, LocalDateTime> findByStudent(long studentId) {
        Map<Long, LocalDateTime> startedAt = new HashMap<>();
        jdbcTemplate.query("SELECT exercise_id, started_at FROM exercise_start WHERE student_id = ?",
                rs -> {
                    startedAt.put(rs.getLong("exercise_id"), rs.getTimestamp("started_at").toLocalDateTime());
                }, studentId);
        return startedAt;
    }

    @Override
    public void save(long exerciseId, long studentId, LocalDateTime startedAt) {
        try {
            jdbcTemplate.update("INSERT INTO exercise_start (exercise_id, student_id, started_at) VALUES (?, ?, ?)",
                    exerciseId, studentId, Timestamp.valueOf(startedAt));
        } catch (DuplicateKeyException e) {
            throw new ConflictException("Cet exercice est déjà démarré pour cet étudiant");
        }
    }
}
