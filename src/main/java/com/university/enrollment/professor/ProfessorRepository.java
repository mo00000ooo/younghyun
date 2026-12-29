package com.university.enrollment.professor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProfessorRepository extends JpaRepository<Professor, String> {

    @Query(value = """
            select p from Professor p join fetch p.department
            where lower(p.name) like :pattern escape '!'
              and (:departmentId is null or p.department.id = :departmentId)
            order by p.id
            """,
            countQuery = """
            select count(p) from Professor p
            where lower(p.name) like :pattern escape '!'
              and (:departmentId is null or p.department.id = :departmentId)
            """)
    Page<Professor> search(String pattern, Long departmentId, Pageable pageable);
}
