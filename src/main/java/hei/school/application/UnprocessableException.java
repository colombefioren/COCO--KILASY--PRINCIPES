package hei.school.application;

/** The request is well formed but a business rule forbids it now (for example a timed exercise whose time is over). */
public class UnprocessableException extends RuntimeException {

    public UnprocessableException(String message) {
        super(message);
    }
}
