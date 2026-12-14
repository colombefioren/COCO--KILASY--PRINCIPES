package hei.school.application;

/** The request is refused because of what the caller sent. The message tells the caller what to fix. */
public class InvalidInputException extends RuntimeException {

    public InvalidInputException(String message) {
        super(message);
    }
}
