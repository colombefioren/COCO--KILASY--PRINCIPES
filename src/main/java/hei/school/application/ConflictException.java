package hei.school.application;

/** The request clashes with what Kilasy already holds. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
