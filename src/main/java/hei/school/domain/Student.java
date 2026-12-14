package hei.school.domain;

/** A student of Kilasy. */
public record Student(long id, String reference, String fullName, String email, String phone, String cohort) {
}
