package hei.school.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import hei.school.application.ConflictException;
import hei.school.application.InvalidInputException;
import hei.school.application.NotFoundException;
import hei.school.application.UnprocessableException;

/** The only place that turns a refused request into an HTTP answer: {"error": "<message>"}. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final String UNREADABLE_BODY =
            "Le corps de la requête est absent ou illisible : il doit être un JSON valide avec les types attendus";

    @ExceptionHandler(InvalidInputException.class)
    ResponseEntity<Map<String, String>> invalidInput(InvalidInputException e) {
        return answer(HttpStatus.BAD_REQUEST, e);
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<Map<String, String>> notFound(NotFoundException e) {
        return answer(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<Map<String, String>> conflict(ConflictException e) {
        return answer(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(UnprocessableException.class)
    ResponseEntity<Map<String, String>> unprocessable(UnprocessableException e) {
        return answer(HttpStatus.UNPROCESSABLE_CONTENT, e);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> unreadableBody(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(Map.of("error", UNREADABLE_BODY));
    }

    private static ResponseEntity<Map<String, String>> answer(HttpStatus status, RuntimeException e) {
        return ResponseEntity.status(status).body(Map.of("error", e.getMessage()));
    }
}
