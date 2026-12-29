package com.university.enrollment.course;

import com.university.enrollment.common.PageLimits;
import com.university.enrollment.common.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CourseController {

    private final CourseQueryService courseQueryService;

    CourseController(CourseQueryService courseQueryService) {
        this.courseQueryService = courseQueryService;
    }

    @GetMapping("/courses")
    PageResponse<CourseResponse> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String professorId,
            @RequestParam(defaultValue = PageLimits.DEFAULT_PAGE) @Min(0) @Max(PageLimits.MAX_PAGE) int page,
            @RequestParam(defaultValue = PageLimits.DEFAULT_SIZE) @Min(1) @Max(PageLimits.MAX_SIZE) int size) {
        return courseQueryService.search(keyword, departmentId, professorId, page, size);
    }
}
