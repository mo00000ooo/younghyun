package com.university.enrollment.course;

import java.util.Locale;

/** 강좌 정보 중 서버가 실행되는 동안 바뀌지 않는 것. 계속 바뀌는 현재 인원은 넣지 않는다. */
record CourseInfo(
        Long id, String code, String section, String name, int credits, int capacity, String schedule,
        Long departmentId, String departmentName, String professorId, String professorName) {

    static CourseInfo from(Course course) {
        return new CourseInfo(
                course.getId(), course.getCode(), course.getSection(), course.getName(),
                course.getCredits(), course.getCapacity(), course.schedule(),
                course.getDepartment().getId(), course.getDepartment().getName(),
                course.getProfessor().getId(), course.getProfessor().getName());
    }

    /** @param keyword 소문자로 바꾼 검색어 */
    boolean matches(String keyword) {
        return contains(name, keyword) || contains(code, keyword) || contains(professorName, keyword);
    }

    private static boolean contains(String text, String keyword) {
        return text.toLowerCase(Locale.ROOT).contains(keyword);
    }
}
