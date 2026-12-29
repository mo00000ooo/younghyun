package com.university.enrollment.enrollment;

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.WEDNESDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.university.enrollment.support.ApiTest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TimetableApiTest extends ApiTest {

    @Test
    @DisplayName("6-3 신청한 강좌가 없으면 빈 시간표를 반환한다")
    void emptyTimetable() {
        Response response = get("/timetable", student(data.student()));

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.<String>get("$.semester")).isEqualTo("2027-1");
        assertThat(response.<List<?>>get("$.courses")).isEmpty();
        assertThat(response.<Integer>get("$.totalCredits")).isZero();
        assertThat(response.<Integer>get("$.remainingCredits")).isEqualTo(18);
    }

    @Test
    @DisplayName("6-4, 6-6 일주일에 두 번 있는 강좌도 한 번만 나오고, 직원도 같은 내용을 본다")
    void countsCreditsOnce() {
        String student = data.student();
        enroll(student, data.course(3, 30, time(WEDNESDAY, "09:00", "10:30"), time(MONDAY, "09:00", "10:30")));

        Response mine = get("/timetable", student(student));

        assertThat(mine.<List<String>>get("$.courses[*].schedule"))
                .containsExactly("월 09:00-10:30, 수 09:00-10:30");
        assertThat(mine.<Integer>get("$.totalCredits")).isEqualTo(3);
        assertThat(get("/students/" + student + "/timetable", staff()).body()).isEqualTo(mine.body());
    }

    @Test
    @DisplayName("6-5 학생과 교수는 학번을 지정해 조회할 수 없다")
    void onlyStaffChoosesStudent() {
        String student = data.student();
        String path = "/students/" + student + "/timetable";

        assertThat(get(path, student(student)).status()).isEqualTo(403);
        assertThat(get(path, professor("101001")).status()).isEqualTo(403);
        assertThat(get(path).status()).isEqualTo(401);
        assertThat(get("/timetable", staff()).status()).isEqualTo(403);
    }

    @Test
    @DisplayName("6-7 등록되지 않은 학번은 404를 반환한다")
    void unknownStudent() {
        assertThat(get("/students/00000000/timetable", staff()).code()).isEqualTo("STUDENT_NOT_FOUND");
        assertThat(get("/timetable", student("00000000")).code()).isEqualTo("STUDENT_NOT_FOUND");
    }
}
