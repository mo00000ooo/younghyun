package com.university.enrollment.student;

import com.university.enrollment.auth.RequestUser;
import com.university.enrollment.auth.Role;
import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import com.university.enrollment.common.PageResponse;
import com.university.enrollment.common.SearchKeyword;
import com.university.enrollment.course.Course;
import com.university.enrollment.course.CourseRepository;
import com.university.enrollment.enrollment.EnrollmentRepository;
import com.university.enrollment.enrollment.EnrollmentRepository.StudentCredits;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class StudentQueryService {

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;

    StudentQueryService(StudentRepository studentRepository, CourseRepository courseRepository,
                        EnrollmentRepository enrollmentRepository) {
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    PageResponse<StudentResponse> search(RequestUser user, String keyword, Long courseId, int page, int size) {
        checkAccess(user, courseId);
        Page<Student> students = studentRepository.search(
                SearchKeyword.toPattern(keyword), courseId, PageRequest.of(page, size));
        if (user.role() != Role.STAFF) {
            return PageResponse.from(students.map(student -> StudentResponse.of(student, null)));
        }
        Map<String, Long> credits = creditsOf(students.getContent());
        return PageResponse.from(students.map(
                student -> StudentResponse.of(student, credits.getOrDefault(student.getId(), 0L))));
    }

    /** 교수는 담당 강좌를 지정했을 때만 조회할 수 있다. */
    private void checkAccess(RequestUser user, Long courseId) {
        boolean professor = user.role() == Role.PROFESSOR;
        if (courseId == null) {
            if (professor) {
                throw new ApiException(ErrorCode.FORBIDDEN);
            }
            return;
        }
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ApiException(ErrorCode.COURSE_NOT_FOUND));
        if (professor && !course.getProfessor().getId().equals(user.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }

    private Map<String, Long> creditsOf(List<Student> students) {
        return enrollmentRepository.sumCredits(students.stream().map(Student::getId).toList()).stream()
                .collect(Collectors.toMap(StudentCredits::studentId, StudentCredits::credits));
    }
}
