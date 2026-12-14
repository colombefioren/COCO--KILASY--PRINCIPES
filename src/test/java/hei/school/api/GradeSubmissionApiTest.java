package hei.school.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;

/**
 * PUT /submissions/{id}/grade
 *
 * Demo submissions used here (see data.sql):
 * 1 Alice, bubble sort, on time, graded 16 | 2 Bob, 1 day late | 3 Clara, 3 days late | 4 David, 8 days late
 * 5 Felix, bubble sort, on time, not graded | 11 Emma, SQL queries (max 40), on time.
 */
@ExtendWith(OutputCaptureExtension.class)
class GradeSubmissionApiTest extends ApiTest {

    private static final long ALICE_BUBBLE_SORT = 1;
    private static final long BOB_ONE_DAY_LATE = 2;
    private static final long CLARA_THREE_DAYS_LATE = 3;
    private static final long DAVID_EIGHT_DAYS_LATE = 4;
    private static final long FELIX_NOT_GRADED = 5;
    private static final long EMMA_SQL_QUERIES = 11;

    private Response grade(long submission, String jsonBody) {
        return put("/submissions/" + submission + "/grade", jsonBody);
    }

    @Test
    void thePointsAreRequired() {
        Response answer = grade(FELIX_NOT_GRADED, "{}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("points est obligatoire");
    }

    @Test
    void missingPointsAreReportedBeforeAnUnknownSubmission() {
        Response answer = grade(999, "{}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("points est obligatoire");
    }

    @Test
    void anUnknownSubmissionIsNotFound() {
        Response answer = grade(999, "{\"points\": 10}");

        assertThat(answer.status()).isEqualTo(404);
        assertThat(answer.error()).isEqualTo("Soumission introuvable");
    }

    @Test
    void pointsAboveTheScaleOfTheExerciseAreRefused() {
        Response answer = grade(FELIX_NOT_GRADED, "{\"points\": 20.5}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Les points doivent être entre 0 et 20.0");
    }

    @Test
    void negativePointsAreRefused() {
        Response answer = grade(FELIX_NOT_GRADED, "{\"points\": -1}");

        assertThat(answer.status()).isEqualTo(400);
        assertThat(answer.error()).isEqualTo("Les points doivent être entre 0 et 20.0");
    }

    @Test
    void refusedPointsDoNotChangeTheSubmissionNorSendAnEmail() {
        grade(FELIX_NOT_GRADED, "{\"points\": 99}");

        assertThat(rawPointsOf(FELIX_NOT_GRADED)).isNull();
        verifyNoInteractions(mailSender);
    }

    @Test
    void zeroAndTheFullScaleAreAccepted() {
        assertThat(grade(FELIX_NOT_GRADED, "{\"points\": 0}").status()).isEqualTo(200);
        assertThat(grade(FELIX_NOT_GRADED, "{\"points\": 20}").status()).isEqualTo(200);
    }

    @Test
    void aSubmissionOnTimeKeepsItsRawPointsAsGrade() {
        Response answer = grade(FELIX_NOT_GRADED, "{\"points\": 15, \"feedback\": \"Bien\"}");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<Integer>json("$.id")).isEqualTo((int) FELIX_NOT_GRADED);
        assertThat(answer.<Double>json("$.rawPoints")).isEqualTo(15.0);
        assertThat(answer.<Double>json("$.maxPoints")).isEqualTo(20.0);
        assertThat(answer.<Double>json("$.grade")).isEqualTo(15.0);
        assertThat(answer.<Boolean>json("$.late")).isFalse();
        assertThat(answer.<String>json("$.feedback")).isEqualTo("Bien");
    }

    @Test
    void theFeedbackIsOptional() {
        Response answer = grade(FELIX_NOT_GRADED, "{\"points\": 15}");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.<Object>json("$.feedback")).isNull();
    }

    @Test
    void theGradeIsSavedWithItsFeedbackAndTheGradingDate() {
        grade(FELIX_NOT_GRADED, "{\"points\": 15, \"feedback\": \"Bien\"}");

        assertThat(rawPointsOf(FELIX_NOT_GRADED)).isEqualByComparingTo("15");
        assertThat(jdbc.queryForObject("SELECT feedback FROM submission WHERE id = ?", String.class, FELIX_NOT_GRADED))
                .isEqualTo("Bien");
        assertThat(jdbc.queryForObject("SELECT graded_at FROM submission WHERE id = ?", Object.class, FELIX_NOT_GRADED))
                .isNotNull();
    }

    @Test
    void oneStartedDayLateCostsTenPercent() {
        Response answer = grade(BOB_ONE_DAY_LATE, "{\"points\": 16}");

        assertThat(answer.<Boolean>json("$.late")).isTrue();
        assertThat(answer.<Double>json("$.rawPoints")).isEqualTo(16.0);
        assertThat(answer.<Double>json("$.grade")).isEqualTo(14.4);
    }

    @Test
    void threeDaysLateCostThirtyPercent() {
        Response answer = grade(CLARA_THREE_DAYS_LATE, "{\"points\": 16}");

        assertThat(answer.<Double>json("$.grade")).isEqualTo(11.2);
    }

    @Test
    void thePenaltyIsCappedAtFiftyPercent() {
        Response answer = grade(DAVID_EIGHT_DAYS_LATE, "{\"points\": 16}");

        assertThat(answer.<Double>json("$.grade")).isEqualTo(8.0);
    }

    @Test
    void theGradeOutOf20IsRoundedHalfUpToOneDecimal() {
        // 27.5 out of 40 is 13.75 out of 20
        Response answer = grade(EMMA_SQL_QUERIES, "{\"points\": 27.5}");

        assertThat(answer.<Double>json("$.maxPoints")).isEqualTo(40.0);
        assertThat(answer.<Double>json("$.grade")).isEqualTo(13.8);
    }

    @Test
    void theAnswerUsesThePointsAsSentWhileTheDatabaseKeepsTwoDecimals() {
        Response answer = grade(FELIX_NOT_GRADED, "{\"points\": 15.555}");
        Response detail = get("/submissions/" + FELIX_NOT_GRADED);

        assertThat(answer.<Double>json("$.rawPoints")).isEqualTo(15.555);
        assertThat(answer.<Double>json("$.grade")).isEqualTo(15.6);
        assertThat(detail.<Double>json("$.rawPoints")).isEqualTo(15.56);
        assertThat(detail.<Double>json("$.grade")).isEqualTo(15.6);
    }

    @Test
    void aGradedSubmissionCanBeGradedAgain() {
        Response answer = grade(ALICE_BUBBLE_SORT, "{\"points\": 10}");

        assertThat(answer.status()).isEqualTo(200);
        assertThat(rawPointsOf(ALICE_BUBBLE_SORT)).isEqualByComparingTo("10");
    }

    @Test
    void theStudentReceivesTheGradeByEmail() {
        grade(FELIX_NOT_GRADED, "{\"points\": 15, \"feedback\": \"Bien\"}");

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        SimpleMailMessage email = sent.getValue();
        assertThat(email.getTo()).containsExactly("felix@etu.kilasy.test");
        assertThat(email.getSubject()).isEqualTo("Kilasy : nouvelle note pour Tri à bulles");
        assertThat(email.getText()).startsWith("Bonjour Felix,");
        assertThat(email.getText()).contains("Ta note pour « Tri à bulles » est disponible : 15.0/20.");
        assertThat(email.getText()).contains("Commentaire de l'enseignant : Bien");
    }

    @Test
    void theEmailHasNoFeedbackLineWhenTheTeacherGaveNone() {
        grade(FELIX_NOT_GRADED, "{\"points\": 15}");

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        assertThat(sent.getValue().getText()).doesNotContain("Commentaire de l'enseignant");
    }

    @Test
    void theEmailAnnouncesTheGradeAfterThePenalty() {
        grade(BOB_ONE_DAY_LATE, "{\"points\": 16}");

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        assertThat(sent.getValue().getText()).contains("est disponible : 14.4/20.");
    }

    @Test
    void theStudentAlsoReceivesTheSimulatedSms(CapturedOutput output) {
        grade(FELIX_NOT_GRADED, "{\"points\": 15}");

        assertThat(output.getOut())
                .contains("[SMS] +261 34 00 000 06 : Votre note pour « Tri à bulles » est disponible : 15,0/20.");
    }

    @Test
    void whenTheMailServerIsDownTheRequestFailsButTheGradeStaysSaved() {
        doThrow(new MailSendException("SMTP server is down")).when(mailSender).send(any(SimpleMailMessage.class));

        Response answer = grade(FELIX_NOT_GRADED, "{\"points\": 12}");

        assertThat(answer.status()).isEqualTo(500);
        assertThat(rawPointsOf(FELIX_NOT_GRADED)).isEqualByComparingTo("12");
    }

    private java.math.BigDecimal rawPointsOf(long submission) {
        return jdbc.queryForObject("SELECT raw_points FROM submission WHERE id = ?", java.math.BigDecimal.class, submission);
    }
}
