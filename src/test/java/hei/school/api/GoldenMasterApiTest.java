package hei.school.api;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.core.io.ClassPathResource;

/**
 * Compares the read endpoints, on the demo data, with the answers recorded from the original code.
 * See src/test/resources/golden-master/README.md: the reference files are never regenerated.
 * Names, JSON fields, field types, the order of the lists and every character of the CSV must stay the same.
 */
class GoldenMasterApiTest extends ApiTest {

    private static final int DEMO_SUBMISSIONS = 12;

    static Stream<Arguments> endpoints() {
        List<Arguments> endpoints = new ArrayList<>();
        endpoints.add(Arguments.of("students.json", "/students"));
        endpoints.add(Arguments.of("exercises.json", "/exercises"));
        for (int id = 1; id <= DEMO_SUBMISSIONS; id++) {
            endpoints.add(Arguments.of("submission-" + id + ".json", "/submissions/" + id));
        }
        endpoints.add(Arguments.of("grades.csv", "/exports/grades.csv"));
        return endpoints.stream();
    }

    @ParameterizedTest(name = "{1} answers as in {0}")
    @MethodSource("endpoints")
    void theAnswerIsStillTheOneOfTheOriginalCode(String referenceFile, String path) throws Exception {
        String reference = new ClassPathResource("golden-master/" + referenceFile).getContentAsString(UTF_8);

        Response answer = get(path);

        assertThat(answer.status()).isEqualTo(200);
        if (referenceFile.endsWith(".json")) {
            JSONAssert.assertEquals(reference, answer.body(), JSONCompareMode.STRICT);
        } else {
            assertThat(answer.body()).isEqualTo(reference);
        }
    }
}
