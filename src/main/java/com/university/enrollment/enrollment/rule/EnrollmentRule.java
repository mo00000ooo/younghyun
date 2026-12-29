package com.university.enrollment.enrollment.rule;

import com.university.enrollment.course.Course;
import java.util.List;

/**
 * 신청을 허용할지 판단하는 규칙 하나. 학년이나 선수과목 제한이 생기면 구현체를 추가한다.
 * 같은 학생의 신청이 하나씩 처리되는 상태에서 호출된다. 정원은 동시성 때문에 여기서 검사하지 않는다.
 */
public interface EnrollmentRule {

    /** 규칙에 어긋나면 ApiException을 던진다. */
    void check(Course requested, List<Course> enrolledCourses);
}
