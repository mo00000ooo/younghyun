package com.university.enrollment.enrollment;

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.TUESDAY;
import static java.time.DayOfWeek.WEDNESDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.university.enrollment.enrollment.EnrollmentHistory.Action;
import com.university.enrollment.support.ApiTest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 이름 앞의 번호는 docs/REQUIREMENTS.md의 시나리오 번호다. */
class EnrollmentApiTest extends ApiTest {

    @Autowired
    private EnrollmentHistoryRepository historyRepository;

    @Test
    @DisplayName("4-1 신청하면 현재 인원이 늘고 시간표에 나타난다")
    void enrolls() {
        String student = data.student();
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));

        Response response = enroll(student, course);

        assertThat(response.status()).isEqualTo(201);
        assertThat(response.<String>get("$.studentId")).isEqualTo(student);
        assertThat(response.<String>get("$.schedule")).isEqualTo("월 09:00-10:30");
        assertThat(response.<Integer>get("$.totalCredits")).isEqualTo(3);
        assertThat(response.<Integer>get("$.remainingCredits")).isEqualTo(15);
        assertSeats(course, 1);
        assertThat(get("/timetable", student(student)).<List<Integer>>get("$.courses[*].id"))
                .containsExactly(course.intValue());
    }

    @Test
    @DisplayName("4-3 시간이 겹치면 거절하고 아무것도 바꾸지 않는다")
    void rejectsTimeConflict() {
        String student = data.student();
        enroll(student, data.course(3, 30, time(MONDAY, "09:00", "10:30"), time(WEDNESDAY, "09:00", "10:30")));
        Long overlapping = data.course(2, 30, time(WEDNESDAY, "10:00", "12:00"));

        assertRejected(enroll(student, overlapping), 409, "TIME_CONFLICT");
        assertSeats(overlapping, 0);
        assertThat(historyRepository.findByStudentIdAndCourseIdOrderById(student, overlapping)).isEmpty();
    }

    @Test
    @DisplayName("4-4 16학점에서 3학점을 신청하면 거절한다")
    void rejectsOverCreditLimit() {
        String student = data.student();
        enroll(student, data.course(16, 30, time(MONDAY, "09:00", "10:00")));
        Long course = data.course(3, 30, time(TUESDAY, "09:00", "10:30"));

        assertRejected(enroll(student, course), 409, "CREDIT_LIMIT_EXCEEDED");
        assertSeats(course, 0);
    }

    @Test
    @DisplayName("4-6 교수와 직원은 신청할 수 없다")
    void onlyStudentsEnroll() {
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));
        String body = "{\"courseId\": %d}".formatted(course);

        assertRejected(send("POST", "/enrollments", body, professor("101001")), 403, "FORBIDDEN");
        assertRejected(send("POST", "/enrollments", body, staff()), 403, "FORBIDDEN");
        assertRejected(send("POST", "/enrollments", body), 401, "UNAUTHENTICATED");
        assertSeats(course, 0);
    }

    @Test
    @DisplayName("4-7 정확히 18학점은 신청할 수 있다")
    void allowsExactly18Credits() {
        String student = data.student();
        enroll(student, data.course(15, 30, time(MONDAY, "09:00", "10:00")));

        Response response = enroll(student, data.course(3, 30, time(TUESDAY, "09:00", "10:30")));

        assertThat(response.status()).isEqualTo(201);
        assertThat(response.<Integer>get("$.remainingCredits")).isZero();
    }

    @Test
    @DisplayName("4-8 앞 강의가 끝나는 시각에 시작하는 강의는 신청할 수 있다")
    void allowsBackToBackClasses() {
        String student = data.student();
        enroll(student, data.course(3, 30, time(MONDAY, "09:00", "10:30")));

        assertThat(enroll(student, data.course(3, 30, time(MONDAY, "10:30", "12:00"))).status()).isEqualTo(201);
    }

    @Test
    @DisplayName("4-9 이미 신청한 강좌는 다시 신청할 수 없다")
    void rejectsDuplicate() {
        String student = data.student();
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));
        enroll(student, course);

        assertRejected(enroll(student, course), 409, "ALREADY_ENROLLED");
        assertSeats(course, 1);
    }

    @Test
    @DisplayName("4-10 등록되지 않은 학번과 없는 강좌는 거절한다")
    void rejectsUnknownStudentAndCourse() {
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));

        assertRejected(enroll("00000000", course), 404, "STUDENT_NOT_FOUND");
        assertRejected(enroll(data.student(), 999_999L), 404, "COURSE_NOT_FOUND");
        assertSeats(course, 0);
    }

    @Test
    @DisplayName("4-11 시간이 겹치지 않으면 같은 과목의 다른 분반도 신청할 수 있다")
    void allowsAnotherSection() {
        String student = data.student();
        String professor = data.professor("분반교수");
        Long first = data.course("SEC101", "01", professor, "분반과목", 3, 30, time(MONDAY, "09:00", "10:30"));
        Long second = data.course("SEC101", "02", professor, "분반과목", 3, 30, time(TUESDAY, "09:00", "10:30"));
        enroll(student, first);

        assertThat(enroll(student, second).status()).isEqualTo(201);
    }

    @Test
    @DisplayName("정원이 찬 강좌는 거절하고 신청 내역과 이력을 남기지 않는다")
    void rejectsFullCourse() {
        Long course = data.course(3, 1, time(MONDAY, "09:00", "10:30"));
        enroll(data.student(), course);
        String late = data.student();

        assertRejected(enroll(late, course), 409, "COURSE_FULL");
        assertSeats(course, 1);
        assertThat(historyRepository.findByStudentIdAndCourseIdOrderById(late, course)).isEmpty();
    }

    @Test
    @DisplayName("신청 본문이 올바르지 않으면 400을 반환한다")
    void rejectsInvalidBody() {
        String[] headers = student(data.student());

        assertRejected(send("POST", "/enrollments", "{}", headers), 400, "INVALID_REQUEST");
        assertRejected(send("POST", "/enrollments", "{\"courseId\": \"가\"}", headers), 400, "INVALID_REQUEST");
        assertRejected(send("POST", "/enrollments", "{", headers), 400, "INVALID_REQUEST");
        assertRejected(send("DELETE", "/enrollments/abc", null, headers), 400, "INVALID_REQUEST");
    }

    @Test
    @DisplayName("5-1, 5-3 취소하면 현재 인원이 줄고, 다시 취소하면 거절한다")
    void cancels() {
        String student = data.student();
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));
        enroll(student, course);

        assertThat(cancel(student, course).status()).isEqualTo(204);
        assertSeats(course, 0);
        assertThat(get("/timetable", student(student)).<List<Integer>>get("$.courses")).isEmpty();
        assertRejected(cancel(student, course), 404, "ENROLLMENT_NOT_FOUND");
        assertSeats(course, 0);
    }

    @Test
    @DisplayName("취소할 때 등록되지 않은 학번과 없는 강좌를 구분한다")
    void cancelReportsReason() {
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));

        assertRejected(cancel("00000000", course), 404, "STUDENT_NOT_FOUND");
        assertRejected(cancel(data.student(), 999_999L), 404, "COURSE_NOT_FOUND");
    }

    @Test
    @DisplayName("5-5 교수와 직원은 취소할 수 없다")
    void onlyStudentsCancel() {
        assertRejected(send("DELETE", "/enrollments/1", null, professor("101001")), 403, "FORBIDDEN");
        assertRejected(send("DELETE", "/enrollments/1", null, staff()), 403, "FORBIDDEN");
    }

    @Test
    @DisplayName("5-6, 5-8 취소한 강좌를 다시 신청할 수 있고 이력이 순서대로 남는다")
    void enrollsAgainAfterCancel() {
        String student = data.student();
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));
        enroll(student, course);
        cancel(student, course);

        assertThat(enroll(student, course).status()).isEqualTo(201);
        assertThat(historyRepository.findByStudentIdAndCourseIdOrderById(student, course))
                .extracting(EnrollmentHistory::getAction)
                .containsExactly(Action.ENROLLED, Action.CANCELLED, Action.ENROLLED);
    }

    @Test
    @DisplayName("5-7 취소한 사이 자리가 차면 다시 신청할 수 없다")
    void losesSeatAfterCancel() {
        String student = data.student();
        Long course = data.course(3, 1, time(MONDAY, "09:00", "10:30"));
        enroll(student, course);
        cancel(student, course);
        enroll(data.student(), course);

        assertRejected(enroll(student, course), 409, "COURSE_FULL");
    }

    private void assertRejected(Response response, int status, String code) {
        assertThat(response.status()).isEqualTo(status);
        assertThat(response.code()).isEqualTo(code);
    }

    private void assertSeats(Long courseId, int expected) {
        assertThat(courseRepository.findById(courseId).orElseThrow().getEnrolled()).isEqualTo(expected);
        assertThat(enrollmentRepository.countByCourseId(courseId)).isEqualTo(expected);
    }
}
