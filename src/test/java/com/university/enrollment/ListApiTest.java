package com.university.enrollment;

import static java.time.DayOfWeek.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.university.enrollment.support.ApiTest;
import jakarta.persistence.EntityManagerFactory;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 학생, 강좌, 교수, 학과 목록 조회. */
class ListApiTest extends ApiTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    @DisplayName("1-1 직원은 이름과 학번으로 학생을 찾고 신청 학점을 본다")
    void staffSearchesStudents() {
        String student = data.student("남궁검색");
        data.student("남궁검색");
        enroll(student, data.course(3, 30, time(MONDAY, "09:00", "10:30")));

        assertThat(get("/students?keyword=" + encode("궁검"), staff()).<Integer>get("$.totalElements")).isEqualTo(2);
        Response byId = get("/students?keyword=" + student, staff());
        assertThat(byId.<List<Integer>>get("$.content[*].enrolledCredits")).containsExactly(3);
    }

    @Test
    @DisplayName("1-2, 1-3 강좌로 거르면 수강생만 나오고, 교수에게는 신청 학점을 숨긴다")
    void listsCourseStudents() {
        String professor = data.professor("명단교수");
        Long course = data.course(professor, "명단과목", 3, 30, time(MONDAY, "09:00", "10:30"));
        List<String> students = data.students(2);
        enroll(students.get(1), course);
        enroll(students.get(0), course);

        Response forStaff = get("/students?courseId=" + course, staff());
        Response forProfessor = get("/students?courseId=" + course, professor(professor));

        assertThat(forStaff.<List<String>>get("$.content[*].id")).isEqualTo(students);
        assertThat(forProfessor.<List<String>>get("$.content[*].id")).isEqualTo(students);
        assertThat(forStaff.body()).contains("enrolledCredits");
        assertThat(forProfessor.body()).doesNotContain("enrolledCredits");
    }

    @Test
    @DisplayName("1-4 교수는 담당이 아닌 강좌와 전체 학생을 조회할 수 없다")
    void professorSeesOwnCoursesOnly() {
        Long course = data.course(3, 30, time(MONDAY, "09:00", "10:30"));
        String other = data.professor("다른교수");

        assertThat(get("/students?courseId=" + course, professor(other)).status()).isEqualTo(403);
        assertThat(get("/students", professor(other)).status()).isEqualTo(403);
    }

    @Test
    @DisplayName("1-5 학생은 학생 목록을 조회할 수 없고, 사용자 정보가 올바르지 않으면 401이다")
    void rejectsStudentsAndAnonymous() {
        assertThat(get("/students", student("20240001")).status()).isEqualTo(403);
        assertThat(get("/students").status()).isEqualTo(401);
        assertThat(get("/students", user("staff1", "ADMIN")).status()).isEqualTo(401);
        assertThat(get("/students", "X-User-Role", "STAFF").status()).isEqualTo(401);
    }

    @Test
    @DisplayName("1-6 없는 강좌는 404, 신청자가 없는 강좌는 빈 목록이다")
    void distinguishesUnknownCourse() {
        Long empty = data.course(3, 30, time(MONDAY, "09:00", "10:30"));

        assertThat(get("/students?courseId=999999", staff()).code()).isEqualTo("COURSE_NOT_FOUND");
        assertThat(get("/students?courseId=" + empty, staff()).<List<?>>get("$.content")).isEmpty();
    }

    @Test
    @DisplayName("2-1, 2-6 누구나 학과별 강좌를 조회하고, 필수 정보가 모두 나온다")
    void listsCoursesByDepartment() {
        Response response = get("/courses?departmentId=2&size=100");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<Integer>get("$.totalElements")).isEqualTo(36);
        assertThat(response.<List<Integer>>get("$.content[*].departmentId")).containsOnly(2);
        for (String field : List.of("id", "name", "credits", "capacity", "enrolled", "schedule", "professorName")) {
            assertThat(response.<List<?>>get("$.content[*]." + field)).hasSize(36).doesNotContainNull();
        }
    }

    @Test
    @DisplayName("2-2, 2-5 강좌명, 코드, 교수명으로 검색하고 교번으로 거른다")
    void searchesCourses() {
        String professor = data.professor("제갈검색");
        Long id = data.course("ZZQ777", "01", professor, "희귀한강좌", 3, 30, time(MONDAY, "09:00", "10:30"));

        for (String query : List.of("keyword=" + encode("귀한강"), "keyword=zzq7", "keyword=" + encode("제갈검"),
                "professorId=" + professor, "departmentId=1&keyword=ZZQ777")) {
            assertThat(get("/courses?" + query).<List<Integer>>get("$.content[*].id")).as(query)
                    .containsExactly(id.intValue());
        }
        assertThat(get("/courses?departmentId=2&keyword=ZZQ777").<List<?>>get("$.content")).isEmpty();
    }

    @Test
    @DisplayName("강좌 목록은 SQL 한 번으로 조회하고, 현재 인원은 신청과 취소 직후의 값이다")
    void readsOnlyEnrolledCountFromDatabase() {
        String student = data.student();
        Long course = data.course(data.professor("인원교수"), "인원확인", 3, 30, time(MONDAY, "09:00", "10:30"));
        String path = "/courses?departmentId=1&keyword=" + encode("인원확인");

        enroll(student, course);
        assertThat(get(path).<List<Integer>>get("$.content[*].enrolled")).containsExactly(1);
        cancel(student, course);

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        try {
            statistics.clear();
            assertThat(get(path).<List<Integer>>get("$.content[*].enrolled")).containsExactly(0);
            assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    @Test
    @DisplayName("검색어의 %와 _는 기호가 아니라 글자로 찾는다")
    void escapesWildcards() {
        assertThat(get("/courses?keyword=%25").<Integer>get("$.totalElements")).isZero();
        assertThat(get("/courses?keyword=_").<Integer>get("$.totalElements")).isZero();
    }

    @Test
    @DisplayName("3-1, 3-3, 3-4 교수를 이름과 학과로 찾는다")
    void searchesProfessors() {
        String professor = data.professor("독고검색");

        Response byName = get("/professors?keyword=" + encode("독고"));
        assertThat(byName.<List<String>>get("$.content[*].id")).containsExactly(professor);
        assertThat(get("/professors?departmentId=3").<Integer>get("$.totalElements")).isEqualTo(10);
        assertThat(get("/professors?keyword=" + encode("없는이름")).<List<?>>get("$.content")).isEmpty();
    }

    @Test
    @DisplayName("없는 학과와 교수로 거르면 404를 반환한다")
    void unknownFilters() {
        assertThat(get("/courses?departmentId=999").code()).isEqualTo("DEPARTMENT_NOT_FOUND");
        assertThat(get("/courses?professorId=000").code()).isEqualTo("PROFESSOR_NOT_FOUND");
        assertThat(get("/professors?departmentId=999").code()).isEqualTo("DEPARTMENT_NOT_FOUND");
    }

    @Test
    @DisplayName("기본 20개를 반환하고 범위를 벗어난 페이지는 400이다")
    void validatesPaging() {
        assertThat(get("/courses").<List<?>>get("$.content")).hasSize(20);
        assertThat(get("/courses?page=1000000&size=100").<List<?>>get("$.content")).isEmpty();
        for (String query : List.of("size=0", "size=101", "page=-1", "page=1000001", "page=a", "departmentId=a")) {
            Response response = get("/courses?" + query);
            assertThat(response.status()).as(query).isEqualTo(400);
            assertThat(response.code()).isEqualTo("INVALID_REQUEST");
        }
    }

    @Test
    @DisplayName("학과 목록은 페이지 없이 모두 반환한다")
    void listsDepartments() {
        assertThat(get("/departments").<List<String>>get("$[*].name")).hasSize(15).contains("컴퓨터공학과");
    }

    @Test
    @DisplayName("없는 주소, 지원하지 않는 메서드와 형식도 같은 에러 형식으로 반환한다")
    void unifiesFrameworkErrors() {
        assertThat(get("/unknown").code()).isEqualTo("ENDPOINT_NOT_FOUND");
        assertThat(send("PUT", "/courses", null).code()).isEqualTo("METHOD_NOT_ALLOWED");
        String[] headers = {"X-User-Id", "20240001", "X-User-Role", "STUDENT"};
        assertThat(send("POST", "/enrollments", null, headers).status()).isEqualTo(400);
        String[] plainText = {"X-User-Id", "20240001", "X-User-Role", "STUDENT", "Content-Type", "text/plain"};
        assertThat(send("POST", "/enrollments", "x", plainText).code()).isEqualTo("UNSUPPORTED_MEDIA_TYPE");
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
