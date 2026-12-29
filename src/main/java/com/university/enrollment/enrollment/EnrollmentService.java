package com.university.enrollment.enrollment;

import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import com.university.enrollment.course.Course;
import com.university.enrollment.course.CourseRepository;
import com.university.enrollment.enrollment.EnrollmentHistory.Action;
import com.university.enrollment.enrollment.rule.CreditLimitRule;
import com.university.enrollment.enrollment.rule.EnrollmentRule;
import com.university.enrollment.student.Student;
import com.university.enrollment.student.StudentRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** 처리 순서의 이유는 docs/REQUIREMENTS.md 4장에 있다. 순서를 바꾸면 동시성 테스트를 다시 확인한다. */
@Service
class EnrollmentService {

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final EnrollmentHistoryRepository historyRepository;
    private final List<EnrollmentRule> rules;

    EnrollmentService(StudentRepository studentRepository, CourseRepository courseRepository,
                      EnrollmentRepository enrollmentRepository, EnrollmentHistoryRepository historyRepository,
                      List<EnrollmentRule> rules) {
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.historyRepository = historyRepository;
        this.rules = rules;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    EnrollmentResponse enroll(String studentId, Long courseId) {
        // 신청 내역을 읽기 전에 잠가야 앞선 신청의 결과를 보고 판단한다.
        Student student = studentRepository.findByIdForUpdate(studentId)
                .orElseThrow(() -> new ApiException(ErrorCode.STUDENT_NOT_FOUND));
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ApiException(ErrorCode.COURSE_NOT_FOUND));
        List<Course> enrolledCourses = courseRepository.findEnrolledBy(studentId);
        rules.forEach(rule -> rule.check(course, enrolledCourses));

        Instant now = Instant.now();
        enrollmentRepository.save(new Enrollment(student, course, now));
        historyRepository.save(new EnrollmentHistory(studentId, courseId, Action.ENROLLED, now));
        enrollmentRepository.flush();

        // 여러 학생이 몰리는 강좌 행은 마지막에 잡아 기다리는 시간을 줄인다.
        if (courseRepository.takeSeat(courseId) == 0) {
            throw new ApiException(ErrorCode.COURSE_FULL);
        }

        int totalCredits = enrolledCourses.stream().mapToInt(Course::getCredits).sum() + course.getCredits();
        return new EnrollmentResponse(
                studentId, courseId, course.getName(), course.getCredits(), course.schedule(),
                totalCredits, CreditLimitRule.MAX_CREDITS - totalCredits);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    void cancel(String studentId, Long courseId) {
        // 먼저 조회해 확인하면 동시에 온 취소가 모두 통과한다. 실제로 지운 건수로 판단한다.
        if (enrollmentRepository.deleteByStudentAndCourse(studentId, courseId) == 0) {
            throw new ApiException(reasonNothingDeleted(studentId, courseId));
        }
        historyRepository.saveAndFlush(
                new EnrollmentHistory(studentId, courseId, Action.CANCELLED, Instant.now()));
        courseRepository.releaseSeat(courseId);
    }

    private ErrorCode reasonNothingDeleted(String studentId, Long courseId) {
        if (!studentRepository.existsById(studentId)) {
            return ErrorCode.STUDENT_NOT_FOUND;
        }
        return courseRepository.existsById(courseId) ? ErrorCode.ENROLLMENT_NOT_FOUND : ErrorCode.COURSE_NOT_FOUND;
    }
}
