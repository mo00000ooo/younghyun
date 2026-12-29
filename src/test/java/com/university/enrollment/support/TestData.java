package com.university.enrollment.support;

import com.university.enrollment.course.ClassTime;
import com.university.enrollment.course.Course;
import com.university.enrollment.course.CourseCatalog;
import com.university.enrollment.department.Department;
import com.university.enrollment.professor.Professor;
import com.university.enrollment.student.Student;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.transaction.support.TransactionTemplate;

/** 테스트마다 초기 데이터와 겹치지 않는 학생, 교수, 강좌를 새로 만든다. */
@TestComponent
public class TestData {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private final EntityManager entityManager;
    private final TransactionTemplate transaction;
    private final CourseCatalog catalog;

    TestData(EntityManager entityManager, TransactionTemplate transaction, CourseCatalog catalog) {
        this.catalog = catalog;
        this.entityManager = entityManager;
        this.transaction = transaction;
    }

    public String student() {
        return student("테스트학생");
    }

    public String student(String name) {
        String id = "9%07d".formatted(SEQUENCE.incrementAndGet());
        transaction.executeWithoutResult(status ->
                entityManager.persist(new Student(id, name, 1, entityManager.find(Department.class, 1L))));
        return id;
    }

    public List<String> students(int count) {
        return IntStream.range(0, count).mapToObj(i -> student()).toList();
    }

    public String professor(String name) {
        String id = "9%05d".formatted(SEQUENCE.incrementAndGet());
        transaction.executeWithoutResult(status ->
                entityManager.persist(new Professor(id, name, entityManager.find(Department.class, 1L))));
        return id;
    }

    public Long course(int credits, int capacity, ClassTime... times) {
        return course(professor("테스트교수"), "테스트강좌", credits, capacity, times);
    }

    public Long course(String professorId, String name, int credits, int capacity, ClassTime... times) {
        return course("TST" + SEQUENCE.incrementAndGet(), "01", professorId, name, credits, capacity, times);
    }

    public Long course(String code, String section, String professorId, String name,
                       int credits, int capacity, ClassTime... times) {
        Long id = transaction.execute(status -> {
            Course course = new Course(code, section, name, credits, capacity,
                    entityManager.find(Professor.class, professorId), List.of(times));
            entityManager.persist(course);
            return course.getId();
        });
        catalog.refresh();
        return id;
    }
}
