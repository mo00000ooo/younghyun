package com.university.enrollment.department;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class DepartmentController {

    private final DepartmentRepository departmentRepository;

    DepartmentController(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @GetMapping("/departments")
    List<DepartmentResponse> list() {
        return departmentRepository.findAll(Sort.by("id")).stream()
                .map(department -> new DepartmentResponse(department.getId(), department.getName()))
                .toList();
    }

    record DepartmentResponse(Long id, String name) {
    }
}
