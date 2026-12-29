package com.university.enrollment.course;

import com.university.enrollment.common.ApiException;
import com.university.enrollment.common.ErrorCode;
import com.university.enrollment.common.PageResponse;
import com.university.enrollment.common.SearchKeyword;
import com.university.enrollment.course.CourseRepository.EnrolledCount;
import com.university.enrollment.department.DepartmentRepository;
import com.university.enrollment.professor.ProfessorRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** 트랜잭션을 열지 않는다. 메모리에서 찾는 동안 DB 연결을 잡고 있지 않기 위해서다. */
@Service
class CourseQueryService {

    private final CourseCatalog catalog;
    private final CourseRepository courseRepository;
    private final DepartmentRepository departmentRepository;
    private final ProfessorRepository professorRepository;

    CourseQueryService(CourseCatalog catalog, CourseRepository courseRepository,
                       DepartmentRepository departmentRepository, ProfessorRepository professorRepository) {
        this.catalog = catalog;
        this.courseRepository = courseRepository;
        this.departmentRepository = departmentRepository;
        this.professorRepository = professorRepository;
    }

    PageResponse<CourseResponse> search(String keyword, Long departmentId, String professorId, int page, int size) {
        List<CourseInfo> courses = catalog.courses();
        checkFilters(courses, departmentId, professorId);

        String normalized = SearchKeyword.normalize(keyword);
        List<CourseInfo> found = courses.stream()
                .filter(course -> departmentId == null || course.departmentId().equals(departmentId))
                .filter(course -> professorId == null || course.professorId().equals(professorId))
                .filter(course -> course.matches(normalized))
                .toList();
        List<CourseInfo> content = found.stream().skip((long) page * size).limit(size).toList();
        int totalPages = (found.size() + size - 1) / size;
        return new PageResponse<>(withEnrolled(content), page, size, found.size(), totalPages);
    }

    /** 맡은 강좌가 있으면 존재하는 것이 확실하므로, 강좌가 하나도 없을 때만 DB에서 확인한다. */
    private void checkFilters(List<CourseInfo> courses, Long departmentId, String professorId) {
        if (departmentId != null
                && courses.stream().noneMatch(course -> course.departmentId().equals(departmentId))
                && !departmentRepository.existsById(departmentId)) {
            throw new ApiException(ErrorCode.DEPARTMENT_NOT_FOUND);
        }
        if (professorId != null
                && courses.stream().noneMatch(course -> course.professorId().equals(professorId))
                && !professorRepository.existsById(professorId)) {
            throw new ApiException(ErrorCode.PROFESSOR_NOT_FOUND);
        }
    }

    /** 현재 인원은 기억해 두지 않고 항상 DB에서 읽는다. */
    private List<CourseResponse> withEnrolled(List<CourseInfo> courses) {
        if (courses.isEmpty()) {
            return List.of();
        }
        Map<Long, Integer> enrolled = courseRepository
                .findEnrolledCounts(courses.stream().map(CourseInfo::id).toList()).stream()
                .collect(Collectors.toMap(EnrolledCount::courseId, EnrolledCount::enrolled));
        return courses.stream().map(course -> CourseResponse.of(course, enrolled.get(course.id()))).toList();
    }
}
