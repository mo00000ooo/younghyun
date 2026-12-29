package com.university.enrollment.student;

import com.university.enrollment.auth.AllowedRoles;
import com.university.enrollment.auth.RequestUser;
import com.university.enrollment.auth.Role;
import com.university.enrollment.common.PageLimits;
import com.university.enrollment.common.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class StudentController {

    private final StudentQueryService studentQueryService;

    StudentController(StudentQueryService studentQueryService) {
        this.studentQueryService = studentQueryService;
    }

    @GetMapping("/students")
    PageResponse<StudentResponse> list(
            @AllowedRoles({Role.STAFF, Role.PROFESSOR}) RequestUser user,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long courseId,
            @RequestParam(defaultValue = PageLimits.DEFAULT_PAGE) @Min(0) @Max(PageLimits.MAX_PAGE) int page,
            @RequestParam(defaultValue = PageLimits.DEFAULT_SIZE) @Min(1) @Max(PageLimits.MAX_SIZE) int size) {
        return studentQueryService.search(user, keyword, courseId, page, size);
    }
}
