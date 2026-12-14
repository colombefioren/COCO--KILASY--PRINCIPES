package hei.school.infrastructure;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import hei.school.application.ExerciseRepository;
import hei.school.domain.Exercise;

/** Adapter: PostgreSQL through JDBC. The only place that maps an exercise row. */
@Repository
public class JdbcExerciseRepository implements ExerciseRepository {

    private static final RowMapper<Exercise> MAPPER = (rs, i) -> {
        Date deadline = rs.getDate("deadline");
        int duration = rs.getInt("duration_minutes");
        Integer durationMinutes = rs.wasNull() ? null : duration;
        return new Exercise(
                rs.getLong("id"),
                rs.getLong("teacher_id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getDouble("max_points"),
                deadline == null ? null : deadline.toLocalDate(),
                durationMinutes);
    };

    private final JdbcTemplate jdbcTemplate;

    public JdbcExerciseRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Exercise> findAll() {
        return jdbcTemplate.query("SELECT * FROM exercise ORDER BY deadline", MAPPER);
    }

    @Override
    public Optional<Exercise> findById(long id) {
        return jdbcTemplate.query("SELECT * FROM exercise WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public long create(long teacherId, String title, String description, double maxPoints,
                       LocalDate deadline, Integer durationMinutes) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO exercise (teacher_id, title, description, max_points, deadline, duration_minutes) "
                        + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class, teacherId, title, description, maxPoints,
                deadline == null ? null : Date.valueOf(deadline), durationMinutes);
    }
}
