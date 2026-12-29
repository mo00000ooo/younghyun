package com.university.enrollment.student;

import com.fasterxml.jackson.annotation.JsonInclude;

/** enrolledCredits는 직원에게만 보여준다. null이면 응답에서 뺀다. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record StudentResponse(
        String id, String name, Long departmentId, String departmentName, int grade, Long enrolledCredits) {

    static StudentResponse of(Student student, Long enrolledCredits) {
        return new StudentResponse(
                student.getId(), student.getName(),
                student.getDepartment().getId(), student.getDepartment().getName(),
                student.getGrade(), enrolledCredits);
    }
}
