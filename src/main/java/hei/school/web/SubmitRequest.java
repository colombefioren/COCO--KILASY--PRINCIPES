package hei.school.web;

/** The body of POST /exercises/{id}/submissions. */
record SubmitRequest(Long studentId, String content, String repoUrl) {
}
