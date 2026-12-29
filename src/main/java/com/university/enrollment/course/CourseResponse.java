package com.university.enrollment.course;

record CourseResponse(
        Long id, String code, String section, String name, int credits, int capacity, int enrolled, String schedule,
        Long departmentId, String departmentName, String professorId, String professorName) {

    static CourseResponse of(CourseInfo course, int enrolled) {
        return new CourseResponse(
                course.id(), course.code(), course.section(), course.name(),
                course.credits(), course.capacity(), enrolled, course.schedule(),
                course.departmentId(), course.departmentName(), course.professorId(), course.professorName());
    }
}
