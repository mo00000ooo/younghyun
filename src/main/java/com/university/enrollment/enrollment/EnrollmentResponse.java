package com.university.enrollment.enrollment;

record EnrollmentResponse(
        String studentId, Long courseId, String courseName, int credits, String schedule,
        int totalCredits, int remainingCredits) {
}
