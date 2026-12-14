package hei.school.web;

import hei.school.application.CreateExercise;

/** The body of POST /exercises. The deadline is the text "YYYY-MM-DD". A property left out is null. */
record CreateExerciseRequest(String title, String description, String deadline, Integer durationMinutes,
                             Double maxPoints, Long teacherId) {

    CreateExercise.Draft toDraft() {
        return new CreateExercise.Draft(title, description, deadline, durationMinutes, maxPoints, teacherId);
    }
}
