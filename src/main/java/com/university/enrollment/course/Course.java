package com.university.enrollment.course;

import com.university.enrollment.department.Department;
import com.university.enrollment.professor.Professor;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** 분반 하나를 나타낸다. 같은 과목의 분반은 code와 name이 같다. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"code", "section"}),
        check = @CheckConstraint(name = "ck_course_enrolled", constraint = "enrolled >= 0 and enrolled <= capacity"))
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String section;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int credits;

    @Column(nullable = false)
    private int capacity;

    /** 동시에 바뀌는 값이라 객체에서 고치지 않고 {@link CourseRepository}의 UPDATE로만 바꾼다. */
    @Column(nullable = false)
    private int enrolled;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Professor professor;

    @ElementCollection
    @CollectionTable(name = "course_class_time")
    private List<ClassTime> classTimes = new ArrayList<>();

    protected Course() {
    }

    public Course(String code, String section, String name, int credits, int capacity,
                  Professor professor, List<ClassTime> classTimes) {
        this.code = code;
        this.section = section;
        this.name = name;
        this.credits = credits;
        this.capacity = capacity;
        this.department = professor.getDepartment();
        this.professor = professor;
        this.classTimes.addAll(classTimes);
    }

    public boolean overlaps(Course other) {
        return classTimes.stream().anyMatch(time -> other.classTimes.stream().anyMatch(time::overlaps));
    }

    /** 예: "월 09:00-10:30, 수 09:00-10:30" */
    public String schedule() {
        return classTimes.stream()
                .sorted(ClassTime.WEEKLY_ORDER)
                .map(ClassTime::label)
                .collect(Collectors.joining(", "));
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getSection() {
        return section;
    }

    public String getName() {
        return name;
    }

    public int getCredits() {
        return credits;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getEnrolled() {
        return enrolled;
    }

    public Department getDepartment() {
        return department;
    }

    public Professor getProfessor() {
        return professor;
    }
}
