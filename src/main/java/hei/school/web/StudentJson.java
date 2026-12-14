package hei.school.web;

import com.fasterxml.jackson.annotation.JsonProperty;

import hei.school.domain.Student;

/** The public shape of a student: the property names of the first version of the API. */
record StudentJson(long id, String reference, @JsonProperty("full_name") String fullName, String email,
                   String phone, String cohort) {

    static StudentJson of(Student student) {
        return new StudentJson(student.id(), student.reference(), student.fullName(), student.email(),
                student.phone(), student.cohort());
    }
}
