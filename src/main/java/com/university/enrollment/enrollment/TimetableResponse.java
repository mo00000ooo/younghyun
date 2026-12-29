package com.university.enrollment.enrollment;

import com.university.enrollment.common.Semester;
import com.university.enrollment.course.Course;
import com.university.enrollment.enrollment.rule.CreditLimitRule;
import com.university.enrollment.student.Student;
import java.util.List;

record TimetableResponse(
        String semester, String studentId, String studentName,
        int totalCredits, int remainingCredits, List<TimetableCourse> courses) {

    record TimetableCourse(
            Long id, String code, String section, String name, int credits, String schedule,
            String professorId, String professorName) {

        static TimetableCourse from(Course course) {
            return new TimetableCourse(
                    course.getId(), course.getCode(), course.getSection(), course.getName(),
                    course.getCredits(), course.schedule(),
                    course.getProfessor().getId(), course.getProfessor().getName());
        }
    }

    static TimetableResponse of(Semester semester, Student student, List<Course> courses) {
        int totalCredits = courses.stream().mapToInt(Course::getCredits).sum();
        return new TimetableResponse(
                semester.label(), student.getId(), student.getName(),
                totalCredits, CreditLimitRule.MAX_CREDITS - totalCredits,
                courses.stream().map(TimetableCourse::from).toList());
    }
}
