package com.university.enrollment.enrollment;

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.TUESDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.university.enrollment.support.ApiTest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

/** 실행 순서는 매번 다르므로 핵심 시나리오는 여러 번 반복한다. */
class EnrollmentConcurrencyTest extends ApiTest {

    @RepeatedTest(10)
    @DisplayName("4-2 한 자리에 100명이 동시에 신청하면 정확히 1명만 성공한다")
    void onlyOneGetsLastSeat() throws Exception {
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));
        data.students(29).forEach(student -> assertThat(enroll(student, course).status()).isEqualTo(201));

        List<Response> responses = enrollTogether(data.students(100), course);

        assertThat(count(responses, 201)).isEqualTo(1);
        assertThat(codes(responses, 409)).hasSize(99).containsOnly("COURSE_FULL");
        assertConsistent(course, 30);
    }

    @RepeatedTest(5)
    @DisplayName("30자리에 100명이 동시에 신청하면 자리를 남기지도 넘기지도 않는다")
    void fillsEverySeat() throws Exception {
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));

        List<Response> responses = enrollTogether(data.students(100), course);

        assertThat(count(responses, 201)).isEqualTo(30);
        assertThat(codes(responses, 409)).hasSize(70).containsOnly("COURSE_FULL");
        assertConsistent(course, 30);
    }

    @RepeatedTest(5)
    @DisplayName("4-5 한 학생이 동시에 신청해도 18학점을 넘지 않는다")
    void keepsCreditLimit() throws Exception {
        String student = data.student();
        List<Long> courses = IntStream.range(0, 10)
                .mapToObj(i -> data.course(3, 30, time(MONDAY, "%02d:00".formatted(9 + i), "%02d:00".formatted(10 + i))))
                .toList();

        List<Response> responses = sendTogether(courses.stream()
                .<Callable<Response>>map(course -> () -> enroll(student, course))
                .toList());

        assertThat(count(responses, 201)).isEqualTo(6);
        assertThat(codes(responses, 409)).hasSize(4).containsOnly("CREDIT_LIMIT_EXCEEDED");
        assertThat(get("/timetable", student(student)).<Integer>get("$.totalCredits")).isEqualTo(18);
    }

    @RepeatedTest(5)
    @DisplayName("4-5 한 학생이 시간이 겹치는 강좌를 동시에 신청하면 하나만 성공한다")
    void keepsTimetableConflictFree() throws Exception {
        String student = data.student();
        List<Long> courses = IntStream.range(0, 10)
                .mapToObj(i -> data.course(1, 30, time(TUESDAY, "09:00", "10:30")))
                .toList();

        List<Response> responses = sendTogether(courses.stream()
                .<Callable<Response>>map(course -> () -> enroll(student, course))
                .toList());

        assertThat(count(responses, 201)).isEqualTo(1);
        assertThat(codes(responses, 409)).hasSize(9).containsOnly("TIME_CONFLICT");
    }

    @RepeatedTest(5)
    @DisplayName("4-9 같은 신청을 동시에 여러 번 보내도 한 번만 신청된다")
    void enrollsOnce() throws Exception {
        String student = data.student();
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));

        List<Response> responses = enrollTogether(Collections.nCopies(20, student), course);

        assertThat(count(responses, 201)).isEqualTo(1);
        assertThat(codes(responses, 409)).hasSize(19).containsOnly("ALREADY_ENROLLED");
        assertConsistent(course, 1);
    }

    @RepeatedTest(5)
    @DisplayName("5-2 같은 취소를 동시에 여러 번 보내도 현재 인원은 1만 줄어든다")
    void cancelsOnce() throws Exception {
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));
        String student = data.student();
        enroll(student, course);
        data.students(5).forEach(other -> enroll(other, course));

        List<Response> responses = sendTogether(
                Collections.nCopies(20, () -> cancel(student, course)));

        assertThat(count(responses, 204)).isEqualTo(1);
        assertThat(codes(responses, 404)).hasSize(19).containsOnly("ENROLLMENT_NOT_FOUND");
        assertConsistent(course, 5);
    }

    @RepeatedTest(5)
    @DisplayName("5-4 정원이 찬 강좌에서 취소와 신청이 섞여도 현재 인원과 신청 건수가 같다")
    void staysConsistentWhenMixed() throws Exception {
        Long course = data.course(3, 20, time(MONDAY, "09:00", "10:30"));
        List<String> enrolled = data.students(20);
        enrolled.forEach(student -> enroll(student, course));

        List<Callable<Response>> requests = new ArrayList<>();
        enrolled.forEach(student -> requests.add(() -> cancel(student, course)));
        data.students(60).forEach(student -> requests.add(() -> enroll(student, course)));
        Collections.shuffle(requests);
        List<Response> responses = sendTogether(requests);

        assertThat(count(responses, 204)).isEqualTo(20);
        assertThat(responses).extracting(Response::status).containsOnly(201, 204, 409);
        assertConsistent(course, (int) count(responses, 201));
    }

    @Test
    @DisplayName("같은 학생이 같은 강좌의 취소와 신청을 동시에 보내도 오류 없이 처리한다")
    void survivesCancelAndEnrollOfSameStudent() throws Exception {
        for (int round = 0; round < 20; round++) {
            String student = data.student();
            Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));
            enroll(student, course);

            List<Response> responses = sendTogether(List.of(
                    () -> cancel(student, course), () -> enroll(student, course)));

            assertThat(responses.get(0).status()).isEqualTo(204);
            assertThat(responses.get(1).status()).isIn(201, 409);
            assertConsistent(course, responses.get(1).status() == 201 ? 1 : 0);
        }
    }

    private List<Response> enrollTogether(List<String> students, Long course) throws Exception {
        return sendTogether(students.stream()
                .<Callable<Response>>map(student -> () -> enroll(student, course))
                .toList());
    }

    private long count(List<Response> responses, int status) {
        return responses.stream().filter(response -> response.status() == status).count();
    }

    private List<String> codes(List<Response> responses, int status) {
        return responses.stream().filter(response -> response.status() == status).map(Response::code).toList();
    }

    private void assertConsistent(Long courseId, int expected) {
        assertThat(enrollmentRepository.countByCourseId(courseId)).isEqualTo(expected);
        assertThat(courseRepository.findById(courseId).orElseThrow().getEnrolled()).isEqualTo(expected);
    }
}
