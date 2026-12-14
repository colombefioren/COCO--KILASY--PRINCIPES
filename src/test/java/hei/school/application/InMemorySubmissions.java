package hei.school.application;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import hei.school.domain.Submission;

/** A test double of the submission port. It remembers when each grade was saved. */
class InMemorySubmissions implements SubmissionRepository {

    private final Map<Long, Submission> byId = new LinkedHashMap<>();
    private final Map<Long, LocalDateTime> gradedAt = new HashMap<>();
    private long lastId = 0;

    Submission add(long exerciseId, long studentId, LocalDateTime submittedAt, BigDecimal rawPoints) {
        long id = ++lastId;
        Submission submission = new Submission(id, exerciseId, studentId, "code", null, submittedAt, rawPoints, null);
        byId.put(id, submission);
        return submission;
    }

    LocalDateTime gradedAt(long submissionId) {
        return gradedAt.get(submissionId);
    }

    @Override
    public boolean existsFor(long exerciseId, long studentId) {
        return byId.values().stream().anyMatch(s -> s.exerciseId() == exerciseId && s.studentId() == studentId);
    }

    @Override
    public long save(long exerciseId, long studentId, String content, String repoUrl, LocalDateTime submittedAt) {
        long id = ++lastId;
        byId.put(id, new Submission(id, exerciseId, studentId, content, repoUrl, submittedAt, null, null));
        return id;
    }

    @Override
    public Optional<Submission> findById(long id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<Submission> findAll() {
        return new ArrayList<>(byId.values());
    }

    @Override
    public List<Submission> findByStudent(long studentId) {
        return byId.values().stream().filter(s -> s.studentId() == studentId).toList();
    }

    @Override
    public void saveGrade(long id, double points, String feedback, LocalDateTime when) {
        byId.put(id, byId.get(id).graded(BigDecimal.valueOf(points), feedback));
        gradedAt.put(id, when);
    }
}
