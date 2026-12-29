package com.university.enrollment.enrollment.rule;

import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import com.university.enrollment.course.Course;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class CreditLimitRule implements EnrollmentRule {

    public static final int MAX_CREDITS = 18;

    @Override
    public void check(Course requested, List<Course> enrolledCourses) {
        int total = enrolledCourses.stream().mapToInt(Course::getCredits).sum() + requested.getCredits();
        if (total > MAX_CREDITS) {
            throw new ApiException(ErrorCode.CREDIT_LIMIT_EXCEEDED);
        }
    }
}
