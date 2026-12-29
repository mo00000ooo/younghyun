package com.university.enrollment.professor;

import com.university.enrollment.common.PageLimits;
import com.university.enrollment.common.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProfessorController {

    private final ProfessorQueryService professorQueryService;

    ProfessorController(ProfessorQueryService professorQueryService) {
        this.professorQueryService = professorQueryService;
    }

    @GetMapping("/professors")
    PageResponse<ProfessorResponse> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = PageLimits.DEFAULT_PAGE) @Min(0) @Max(PageLimits.MAX_PAGE) int page,
            @RequestParam(defaultValue = PageLimits.DEFAULT_SIZE) @Min(1) @Max(PageLimits.MAX_SIZE) int size) {
        return professorQueryService.search(keyword, departmentId, page, size);
    }
}
