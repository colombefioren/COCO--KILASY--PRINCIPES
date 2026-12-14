package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** GET /submissions/{id} */
class SubmissionDetailApiTest extends ApiTest {

    private static final long ALICE_BUBBLE_SORT_GRADED = 1;
    private static final long BOB_BUBBLE_SORT_ONE_DAY_LATE = 2;
    private static final long CLARA_BUBBLE_SORT_GITHUB_LINK = 3;
    private static final long FELIX_BUBBLE_SORT_NOT_GRADED = 5;

    @Test
    void anUnknownSubmissionIsNotFound() {
        Response answer = get("/submissions/999");

        assertThat(answer.status()).isEqualTo(404);
        assertThat(answer.error()).isEqualTo("Soumission introuvable");
    }

    @Test
    void aGradedSubmissionOnTimeShowsItsGradeAndFeedback() {
        Response answer = get("/submissions/" + ALICE_BUBBLE_SORT_GRADED);

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<Integer>json("$.id")).isEqualTo(1);
        assertThat(answer.<String>json("$.exercise")).isEqualTo("Tri à bulles");
        assertThat(answer.<Integer>json("$.studentId")).isEqualTo(1);
        assertThat(answer.<String>json("$.content")).isEqualTo("public class BubbleSort { /* ... */ }");
        assertThat(answer.<Object>json("$.repoUrl")).isNull();
        assertThat(answer.<String>json("$.submittedAt")).isEqualTo("2026-11-09T18:00:00");
        assertThat(answer.<Boolean>json("$.late")).isFalse();
        assertThat(answer.<Double>json("$.rawPoints")).isEqualTo(16.0);
        assertThat(answer.<Double>json("$.grade")).isEqualTo(16.0);
        assertThat(answer.<String>json("$.feedback"))
                .isEqualTo("Correct, pense à arrêter la boucle quand le tableau est trié.");
    }

    @Test
    void aLateGradedSubmissionShowsTheGradeAfterThePenalty() {
        Response answer = get("/submissions/" + BOB_BUBBLE_SORT_ONE_DAY_LATE);

        assertThat(answer.<Boolean>json("$.late")).isTrue();
        assertThat(answer.<Double>json("$.rawPoints")).isEqualTo(16.0);
        assertThat(answer.<Double>json("$.grade")).isEqualTo(14.4);
    }

    @Test
    void aSubmissionSentAsAGithubLinkShowsTheLinkAndNoCode() {
        Response answer = get("/submissions/" + CLARA_BUBBLE_SORT_GITHUB_LINK);

        assertThat(answer.<String>json("$.repoUrl")).isEqualTo("https://github.com/clara/tri-bulles");
        assertThat(answer.<Object>json("$.content")).isNull();
    }

    @Test
    void aSubmissionNotGradedYetHasNeitherPointsNorGradeNorFeedback() {
        Response answer = get("/submissions/" + FELIX_BUBBLE_SORT_NOT_GRADED);

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<Boolean>json("$.late")).isFalse();
        assertThat(answer.has("$.rawPoints")).isFalse();
        assertThat(answer.has("$.grade")).isFalse();
        assertThat(answer.has("$.feedback")).isFalse();
    }

    @Test
    void theGradeShownEqualsTheGradeAnnouncedWhenGrading() {
        Response graded = put("/submissions/" + BOB_BUBBLE_SORT_ONE_DAY_LATE + "/grade", "{\"points\": 13.5}");

        Response detail = get("/submissions/" + BOB_BUBBLE_SORT_ONE_DAY_LATE);

        assertThat(detail.<Double>json("$.grade")).isEqualTo(graded.<Double>json("$.grade"));
    }
}
