package hei.school.api;

import com.jayway.jsonpath.JsonPath;

/** What an HTTP call answered: the status code and the raw body. */
record Response(int status, String body) {

    /** Reads one value of the JSON body with a JsonPath expression such as {@code $.error}. */
    <T> T json(String path) {
        return JsonPath.read(body, path);
    }

    String error() {
        return json("$.error");
    }
}
