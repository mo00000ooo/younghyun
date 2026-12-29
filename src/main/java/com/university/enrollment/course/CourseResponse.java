package com.university.enrollment.course;

record CourseResponse(
        Long id, String code, String section, String name, int credits, int capacity, int enrolled, String schedule,
        Long departmentId, String departmentName, String professorId, String professorName) {

    static CourseResponse from(Course course) {
        return new CourseResponse(
                course.getId(), course.getCode(), course.getSection(), course.getName(),
                course.getCredits(), course.getCapacity(), course.getEnrolled(), course.schedule(),
                course.getDepartment().getId(), course.getDepartment().getName(),
                course.getProfessor().getId(), course.getProfessor().getName());
    }
}
