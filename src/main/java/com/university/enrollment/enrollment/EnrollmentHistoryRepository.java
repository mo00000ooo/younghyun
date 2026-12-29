package com.university.enrollment.enrollment;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentHistoryRepository extends JpaRepository<EnrollmentHistory, Long> {

    List<EnrollmentHistory> findByStudentIdAndCourseIdOrderById(String studentId, Long courseId);
}
