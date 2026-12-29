package com.university.enrollment.seed;

import com.university.enrollment.common.Semester;
import com.university.enrollment.course.Course;
import com.university.enrollment.department.Department;
import com.university.enrollment.enrollment.Enrollment;
import com.university.enrollment.enrollment.EnrollmentHistory;
import com.university.enrollment.enrollment.EnrollmentHistory.Action;
import com.university.enrollment.professor.Professor;
import com.university.enrollment.seed.SeedVocabulary.DepartmentSeed;
import com.university.enrollment.student.Student;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 서버가 시작될 때 초기 데이터를 만든다.
 * /health는 이 작업이 끝나야 200을 반환하므로 비동기로 바꾸지 않는다.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    /** 실행할 때마다 같은 데이터가 나오게 한다. */
    private static final long RANDOM_SEED = 20270302L;
    private static final int PROFESSORS_PER_DEPARTMENT = 10;
    private static final int GRADES = 4;
    private static final int STUDENTS_PER_GRADE = 170;

    private final EntityManager entityManager;
    private final Semester semester;

    DataSeeder(EntityManager entityManager, Semester semester) {
        this.entityManager = entityManager;
        this.semester = semester;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        long startedAt = System.currentTimeMillis();
        Random random = new Random(RANDOM_SEED);
        for (int i = 0; i < SeedVocabulary.DEPARTMENTS.size(); i++) {
            seedDepartment(i, random);
        }
        entityManager.flush();
        // 따로 계산하지 않고 실제 신청 건수로 채워 두 값이 어긋나지 않게 한다.
        entityManager.createQuery(
                "update Course c set c.enrolled = (select count(e) from Enrollment e where e.course.id = c.id)")
                .executeUpdate();
        entityManager.clear();
        log.info("초기 데이터 생성 완료: {}ms", System.currentTimeMillis() - startedAt);
    }

    private void seedDepartment(int index, Random random) {
        DepartmentSeed seed = SeedVocabulary.DEPARTMENTS.get(index);
        Department department = new Department(seed.name(), seed.code());
        entityManager.persist(department);

        List<Professor> professors = new ArrayList<>();
        for (int i = 1; i <= PROFESSORS_PER_DEPARTMENT; i++) {
            // 교번: 1 + 학과 번호 두 자리 + 순번 세 자리
            professors.add(new Professor("1%02d%03d".formatted(index + 1, i), randomName(random), department));
        }
        professors.forEach(entityManager::persist);

        List<Course> courses = new CourseFactory(random, seed, professors).create();
        courses.forEach(entityManager::persist);

        List<StudentPlan> enrollingStudents = new ArrayList<>();
        for (int grade = 1; grade <= GRADES; grade++) {
            int entranceYear = semester.year() - grade + 1;
            for (int i = 1; i <= STUDENTS_PER_GRADE; i++) {
                // 학번: 입학 연도 네 자리 + 순번 네 자리
                String id = "%d%04d".formatted(entranceYear, index * STUDENTS_PER_GRADE + i);
                Student student = new Student(id, randomName(random), grade, department);
                entityManager.persist(student);
                if (random.nextBoolean()) {
                    enrollingStudents.add(new StudentPlan(student));
                }
            }
        }
        new EnrollmentPlanner(random).plan(courses, enrollingStudents);
        enrollingStudents.forEach(this::saveEnrollments);
    }

    private void saveEnrollments(StudentPlan plan) {
        Instant now = Instant.now();
        for (Course course : plan.courses()) {
            entityManager.persist(new Enrollment(plan.student(), course, now));
            entityManager.persist(new EnrollmentHistory(
                    plan.student().getId(), course.getId(), Action.ENROLLED, now));
        }
    }

    private String randomName(Random random) {
        return SeedVocabulary.FAMILY_NAMES.get(random.nextInt(SeedVocabulary.FAMILY_NAMES.size()))
                + SeedVocabulary.GIVEN_NAMES.get(random.nextInt(SeedVocabulary.GIVEN_NAMES.size()));
    }
}
