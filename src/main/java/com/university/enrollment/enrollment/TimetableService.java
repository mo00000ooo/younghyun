package com.university.enrollment.enrollment;

import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import com.university.enrollment.common.Semester;
import com.university.enrollment.course.CourseRepository;
import com.university.enrollment.student.Student;
import com.university.enrollment.student.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TimetableService {

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final Semester semester;

    TimetableService(StudentRepository studentRepository, CourseRepository courseRepository, Semester semester) {
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.semester = semester;
    }

    @Transactional(readOnly = true)
    TimetableResponse find(String studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(ErrorCode.STUDENT_NOT_FOUND));
        return TimetableResponse.of(semester, student, courseRepository.findEnrolledBy(studentId));
    }
}
