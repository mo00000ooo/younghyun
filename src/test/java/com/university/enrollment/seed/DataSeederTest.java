package com.university.enrollment.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.university.enrollment.course.Course;
import com.university.enrollment.course.CourseRepository;
import com.university.enrollment.department.DepartmentRepository;
import com.university.enrollment.professor.ProfessorRepository;
import com.university.enrollment.student.StudentRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** 다른 테스트가 만든 데이터가 섞이지 않도록 별도의 DB를 쓴다. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:seed-test;DB_CLOSE_DELAY=-1")
@Transactional
class DataSeederTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("요구한 규모를 채운다")
    void meetsRequiredScale() {
        assertThat(departmentRepository.count()).isGreaterThanOrEqualTo(10);
        assertThat(professorRepository.count()).isGreaterThanOrEqualTo(100);
        assertThat(courseRepository.count()).isGreaterThanOrEqualTo(500);
        assertThat(studentRepository.count()).isGreaterThanOrEqualTo(10_000);
    }

    @Test
    @DisplayName("현재 인원은 신청 건수와 같고 정원을 넘지 않는다")
    void enrolledMatchesActualCount() {
        Map<Long, Long> counts = entityManager
                .createQuery("select e.course.id, count(e) from Enrollment e group by e.course.id", Object[].class)
                .getResultStream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));

        assertThat(courseRepository.findAll()).allSatisfy(course -> {
            assertThat((long) course.getEnrolled()).isEqualTo(counts.getOrDefault(course.getId(), 0L));
            assertThat(course.getEnrolled()).isLessThanOrEqualTo(course.getCapacity());
        });
    }

    @Test
    @DisplayName("미리 신청한 학생도 18학점과 시간 충돌 규칙을 지킨다")
    void studentsFollowRules() {
        Map<String, List<Course>> timetables = entityManager
                .createQuery("select e.student.id, e.course from Enrollment e", Object[].class)
                .getResultStream()
                .collect(Collectors.groupingBy(row -> (String) row[0],
                        Collectors.mapping(row -> (Course) row[1], Collectors.toList())));

        assertThat(timetables).hasSizeGreaterThan(3_000);
        assertThat(timetables.values()).allSatisfy(courses -> {
            assertThat(courses.stream().mapToInt(Course::getCredits).sum()).isLessThanOrEqualTo(18);
            assertNoOverlap(courses);
        });
    }

    @Test
    @DisplayName("교수는 같은 시간에 두 강좌를 맡지 않는다")
    void professorsAreNotDoubleBooked() {
        assertThat(courseRepository.findAll().stream()
                .collect(Collectors.groupingBy(course -> course.getProfessor().getId())).values())
                .allSatisfy(this::assertNoOverlap);
    }

    @Test
    @DisplayName("학과마다 한 자리 남은 강좌와 정원이 찬 강좌가 있고, 신청하지 않은 학생이 충분하다")
    void preparesCoursesForTesting() {
        Map<Long, List<Course>> byDepartment = courseRepository.findAll().stream()
                .collect(Collectors.groupingBy(course -> course.getDepartment().getId()));
        Long withoutEnrollment = entityManager.createQuery(
                "select count(s) from Student s where s.id not in (select e.student.id from Enrollment e)", Long.class)
                .getSingleResult();

        assertThat(byDepartment.values()).allSatisfy(courses -> {
            assertThat(courses).anyMatch(course -> course.getCapacity() - course.getEnrolled() == 1);
            assertThat(courses).anyMatch(course -> course.getCapacity() == course.getEnrolled());
        });
        assertThat(withoutEnrollment).isGreaterThan(3_000);
    }

    private void assertNoOverlap(List<Course> courses) {
        for (int i = 0; i < courses.size(); i++) {
            for (int j = i + 1; j < courses.size(); j++) {
                assertThat(courses.get(i).overlaps(courses.get(j))).isFalse();
            }
        }
    }
}
