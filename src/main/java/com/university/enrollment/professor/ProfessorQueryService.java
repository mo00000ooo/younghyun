package com.university.enrollment.professor;

import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import com.university.enrollment.common.PageResponse;
import com.university.enrollment.common.SearchKeyword;
import com.university.enrollment.department.DepartmentRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProfessorQueryService {

    private final ProfessorRepository professorRepository;
    private final DepartmentRepository departmentRepository;

    ProfessorQueryService(ProfessorRepository professorRepository, DepartmentRepository departmentRepository) {
        this.professorRepository = professorRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    PageResponse<ProfessorResponse> search(String keyword, Long departmentId, int page, int size) {
        if (departmentId != null && !departmentRepository.existsById(departmentId)) {
            throw new ApiException(ErrorCode.DEPARTMENT_NOT_FOUND);
        }
        return PageResponse.from(professorRepository
                .search(SearchKeyword.toPattern(keyword), departmentId, PageRequest.of(page, size))
                .map(ProfessorResponse::from));
    }
}
