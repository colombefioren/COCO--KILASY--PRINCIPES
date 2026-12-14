package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** A request body that cannot be read at all is refused with a 400 and the same {"error": ...} shape as the rules. */
class UnreadableRequestApiTest extends ApiTest {

    private static final String MESSAGE = "Le corps de la requête est absent ou illisible : il doit être un JSON valide";

    @Test
    void aMissingBodyIsRefused() {
        Response answer = post("/exercises/4/submissions", "");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo(MESSAGE);
    }

    @Test
    void aBodyThatIsNotJsonIsRefused() {
        Response answer = put("/submissions/5/grade", "{points: ");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo(MESSAGE);
    }

    @Test
    void theSameAnswerIsGivenByEveryEndpointThatReadsABody() {
        assertThat(post("/exercises", "").error()).isEqualTo(MESSAGE);
        assertThat(post("/exercises/4/start", "").error()).isEqualTo(MESSAGE);
    }
}
