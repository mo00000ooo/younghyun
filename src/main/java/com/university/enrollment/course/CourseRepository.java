package com.university.enrollment.course;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CourseRepository extends JpaRepository<Course, Long> {

    @Query(value = """
            select c from Course c join fetch c.department join fetch c.professor p
            where (lower(c.name) like :pattern escape '!'
                or lower(c.code) like :pattern escape '!'
                or lower(p.name) like :pattern escape '!')
              and (:departmentId is null or c.department.id = :departmentId)
              and (:professorId is null or p.id = :professorId)
            order by c.id
            """,
            countQuery = """
            select count(c) from Course c join c.professor p
            where (lower(c.name) like :pattern escape '!'
                or lower(c.code) like :pattern escape '!'
                or lower(p.name) like :pattern escape '!')
              and (:departmentId is null or c.department.id = :departmentId)
              and (:professorId is null or p.id = :professorId)
            """)
    Page<Course> search(String pattern, Long departmentId, String professorId, Pageable pageable);

    /** 학생이 지금 신청한 강좌를 강의 시간, 담당 교수와 함께 가져온다. */
    @Query("""
            select distinct c from Course c join fetch c.professor left join fetch c.classTimes
            where c.id in (select e.course.id from Enrollment e where e.student.id = :studentId)
            order by c.id
            """)
    List<Course> findEnrolledBy(String studentId);

    /**
     * 자리가 있을 때만 현재 인원을 늘린다. 확인과 증가가 한 문장이라 동시에 실행돼도 정원을 넘지 않는다.
     *
     * @return 자리를 얻었으면 1, 정원이 찼으면 0
     */
    @Modifying
    @Query("update Course c set c.enrolled = c.enrolled + 1 where c.id = :courseId and c.enrolled < c.capacity")
    int takeSeat(Long courseId);

    @Modifying
    @Query("update Course c set c.enrolled = c.enrolled - 1 where c.id = :courseId")
    int releaseSeat(Long courseId);
}
