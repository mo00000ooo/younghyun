package com.university.enrollment.student;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StudentRepository extends JpaRepository<Student, String> {

    @Query(value = """
            select s from Student s join fetch s.department
            where (s.id like :pattern escape '!' or lower(s.name) like :pattern escape '!')
              and (:courseId is null
                or s.id in (select e.student.id from Enrollment e where e.course.id = :courseId))
            order by s.id
            """,
            countQuery = """
            select count(s) from Student s
            where (s.id like :pattern escape '!' or lower(s.name) like :pattern escape '!')
              and (:courseId is null
                or s.id in (select e.student.id from Enrollment e where e.course.id = :courseId))
            """)
    Page<Student> search(String pattern, Long courseId, Pageable pageable);

    /** 트랜잭션이 끝날 때까지 학생 행을 잠가 같은 학생의 신청을 하나씩 처리한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Student s where s.id = :studentId")
    Optional<Student> findByIdForUpdate(String studentId);
}
