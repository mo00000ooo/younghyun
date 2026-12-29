package com.university.enrollment.seed;

import com.university.enrollment.course.Course;
import com.university.enrollment.enrollment.rule.CreditLimitRule;
import com.university.enrollment.student.Student;
import java.util.ArrayList;
import java.util.List;

/** 초기 신청 내역을 만드는 동안 학생 한 명이 고른 강좌를 기억하고 규칙을 지킨다. */
class StudentPlan {

    private final Student student;
    private final List<Course> courses = new ArrayList<>();

    StudentPlan(Student student) {
        this.student = student;
    }

    /** 같은 과목의 다른 분반은 규칙으로 막지 않지만, 자연스러운 데이터가 되도록 고르지 않는다. */
    boolean canAdd(Course course) {
        int credits = courses.stream().mapToInt(Course::getCredits).sum() + course.getCredits();
        return credits <= CreditLimitRule.MAX_CREDITS
                && courses.stream().noneMatch(chosen ->
                        chosen.getCode().equals(course.getCode()) || chosen.overlaps(course));
    }

    void add(Course course) {
        courses.add(course);
    }

    Student student() {
        return student;
    }

    List<Course> courses() {
        return courses;
    }
}
