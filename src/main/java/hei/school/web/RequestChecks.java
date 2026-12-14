package hei.school.web;

import hei.school.application.InvalidInputException;

/** The checks on the shape of a request, before any business rule is looked at. */
final class RequestChecks {

    private RequestChecks() {
    }

    /** Returns the value, or refuses the request when the caller left it out. */
    static <T> T required(T value, String name) {
        if (value == null) {
            throw new InvalidInputException(name + " est obligatoire");
        }
        return value;
    }
}
