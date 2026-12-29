package com.university.enrollment.course;

import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import com.university.enrollment.common.PageResponse;
import com.university.enrollment.common.SearchKeyword;
import com.university.enrollment.department.DepartmentRepository;
import com.university.enrollment.professor.ProfessorRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CourseQueryService {

    private final CourseRepository courseRepository;
    private final DepartmentRepository departmentRepository;
    private final ProfessorRepository professorRepository;

    CourseQueryService(CourseRepository courseRepository, DepartmentRepository departmentRepository,
                       ProfessorRepository professorRepository) {
        this.courseRepository = courseRepository;
        this.departmentRepository = departmentRepository;
        this.professorRepository = professorRepository;
    }

    @Transactional(readOnly = true)
    PageResponse<CourseResponse> search(String keyword, Long departmentId, String professorId, int page, int size) {
        if (departmentId != null && !departmentRepository.existsById(departmentId)) {
            throw new ApiException(ErrorCode.DEPARTMENT_NOT_FOUND);
        }
        if (professorId != null && !professorRepository.existsById(professorId)) {
            throw new ApiException(ErrorCode.PROFESSOR_NOT_FOUND);
        }
        return PageResponse.from(courseRepository
                .search(SearchKeyword.toPattern(keyword), departmentId, professorId, PageRequest.of(page, size))
                .map(CourseResponse::from));
    }
}
