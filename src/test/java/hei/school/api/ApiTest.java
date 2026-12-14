package hei.school.api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Starts the whole application on a random port, on a real PostgreSQL, and calls it over HTTP.
 * The tests pin what the API does today, so that a refactoring cannot change it unnoticed.
 *
 * Every test starts from the demo data of data.sql. All the API test classes extend this one
 * so that they share a single Spring context, and therefore a single PostgreSQL container.
 * The mail server is replaced by a mock: no email leaves the test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresContainerConfiguration.class)
abstract class ApiTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private DataSource dataSource;

    @Autowired
    protected JdbcTemplate jdbc;

    @MockitoBean
    protected JavaMailSender mailSender;

    @BeforeEach
    void resetToDemoData() {
        jdbc.execute("TRUNCATE teacher, student, exercise, exercise_start, submission RESTART IDENTITY CASCADE");
        ResourceDatabasePopulator demoData = new ResourceDatabasePopulator(new ClassPathResource("data.sql"));
        demoData.setSqlScriptEncoding("UTF-8");
        demoData.execute(dataSource);
    }

    protected Response get(String path) {
        return call("GET", path, HttpRequest.BodyPublishers.noBody());
    }

    protected Response post(String path, String jsonBody) {
        return call("POST", path, HttpRequest.BodyPublishers.ofString(jsonBody));
    }

    protected Response put(String path, String jsonBody) {
        return call("PUT", path, HttpRequest.BodyPublishers.ofString(jsonBody));
    }

    private Response call(String method, String path, HttpRequest.BodyPublisher body) {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body)
                .build();
        try {
            HttpResponse<String> answer = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            return new Response(answer.statusCode(), answer.body(), answer.headers());
        } catch (IOException e) {
            throw new IllegalStateException("The call " + method + " " + path + " failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The call " + method + " " + path + " was interrupted", e);
        }
    }

    /** Inserts an exercise of teacher 1 and returns its id. Pass null for "no deadline" or "no duration". */
    protected long insertExercise(String title, double maxPoints, LocalDate deadline, Integer durationMinutes) {
        return jdbc.queryForObject(
                "INSERT INTO exercise (teacher_id, title, max_points, deadline, duration_minutes) "
                        + "VALUES (1, ?, ?, ?, ?) RETURNING id",
                Long.class, title, maxPoints, deadline == null ? null : java.sql.Date.valueOf(deadline), durationMinutes);
    }

    /** An exercise whose deadline is tomorrow, so that a submission made now is never late. */
    protected long insertOpenExercise() {
        return insertExercise("Exercice ouvert", 20, LocalDate.now().plusDays(1), null);
    }
}
