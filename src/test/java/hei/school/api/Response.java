package hei.school.api;

import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;

/** What an HTTP call answered: the status code and the raw body. */
record Response(int status, String body, java.net.http.HttpHeaders headers) {

    /** Reads one value of the JSON body with a JsonPath expression such as {@code $.error}. */
    <T> T json(String path) {
        return JsonPath.read(body, path);
    }

    /** True when the JSON body has this property, even if its value is null. */
    boolean has(String path) {
        try {
            JsonPath.read(body, path);
            return true;
        } catch (PathNotFoundException e) {
            return false;
        }
    }

    String header(String name) {
        return headers.firstValue(name).orElse(null);
    }

    String error() {
        return json("$.error");
    }
}
