package com.university.enrollment.seed;

import com.university.enrollment.course.Course;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 학과 하나의 학생들이 신청을 진행 중인 상태를 만든다. */
class EnrollmentPlanner {

    private static final int MAX_CHOICES = 4;

    private final Random random;
    private final Map<Course, Integer> seatsLeft = new HashMap<>();

    EnrollmentPlanner(Random random) {
        this.random = random;
    }

    void plan(List<Course> courses, List<StudentPlan> enrollingStudents) {
        List<StudentPlan> students = new ArrayList<>(enrollingStudents);
        Collections.shuffle(students, random);

        // 가장 인기 있는 과목의 1분반은 한 자리만 남기고, 2분반은 모두 채운다.
        Course almostFull = courses.get(0);
        Course full = courses.get(1);
        fill(almostFull, almostFull.getCapacity() - 1, students);
        fill(full, full.getCapacity(), students);

        List<Course> others = courses.subList(2, courses.size());
        others.forEach(course -> seatsLeft.put(course, course.getCapacity()));
        for (StudentPlan student : students) {
            int choices = 1 + random.nextInt(MAX_CHOICES);
            for (int i = 0; i < choices; i++) {
                Course course = others.get(random.nextInt(others.size()));
                if (seatsLeft.get(course) > 0 && student.canAdd(course)) {
                    student.add(course);
                    seatsLeft.merge(course, -1, Integer::sum);
                }
            }
        }
    }

    private void fill(Course course, int count, List<StudentPlan> students) {
        List<StudentPlan> chosen = students.stream().filter(student -> student.canAdd(course)).limit(count).toList();
        if (chosen.size() < count) {
            throw new IllegalStateException("강좌를 채울 학생이 부족합니다: " + course.getCode());
        }
        chosen.forEach(student -> student.add(course));
    }
}
