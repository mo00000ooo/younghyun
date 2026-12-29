package com.university.enrollment.professor;

record ProfessorResponse(String id, String name, Long departmentId, String departmentName) {

    static ProfessorResponse from(Professor professor) {
        return new ProfessorResponse(
                professor.getId(), professor.getName(),
                professor.getDepartment().getId(), professor.getDepartment().getName());
    }
}
