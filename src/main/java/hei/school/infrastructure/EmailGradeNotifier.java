package hei.school.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import hei.school.application.GradeNotifier;
import hei.school.application.GradePublished;

/** Adapter: sends the grade by email (unchanged behavior, including the failure of the request). */
@Component
@Order(1)
public class EmailGradeNotifier implements GradeNotifier {

    private static final Logger log = LoggerFactory.getLogger(EmailGradeNotifier.class);

    private static final String SENDER = "notes@kilasy.test";

    private final JavaMailSender mailSender;

    public EmailGradeNotifier(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void send(GradePublished event) {
        mailSender.send(messageFor(event));
        log.info("Email de note envoyé à {}", event.email());
    }

    /** The email announcing a grade: who it goes to and what it says. */
    private static SimpleMailMessage messageFor(GradePublished event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(SENDER);
        message.setTo(event.email());
        message.setSubject("Kilasy : nouvelle note pour " + event.exerciseTitle());
        message.setText(textFor(event));
        return message;
    }

    private static String textFor(GradePublished event) {
        String firstName = event.studentName().split(" ")[0];
        String text = "Bonjour " + firstName + ",\n\n"
                + "Ta note pour « " + event.exerciseTitle() + " » est disponible : " + event.grade() + "/20.\n";
        if (event.feedback() != null && !event.feedback().isBlank()) {
            text += "\nCommentaire de l'enseignant : " + event.feedback() + "\n";
        }
        return text + "\nL'équipe Kilasy";
    }

    @Override
    public boolean isCritical() {
        return true;
    }
}
