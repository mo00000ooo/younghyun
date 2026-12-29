package com.university.enrollment.enrollment.rule;

import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import com.university.enrollment.course.Course;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
class DuplicateRule implements EnrollmentRule {

    @Override
    public void check(Course requested, List<Course> enrolledCourses) {
        if (enrolledCourses.stream().anyMatch(course -> course.getId().equals(requested.getId()))) {
            throw new ApiException(ErrorCode.ALREADY_ENROLLED);
        }
    }
}
