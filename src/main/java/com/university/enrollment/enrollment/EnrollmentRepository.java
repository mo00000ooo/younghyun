package com.university.enrollment.enrollment;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    record StudentCredits(String studentId, Long credits) {
    }

    @Query("""
            select new com.university.enrollment.enrollment.EnrollmentRepository$StudentCredits(
                e.student.id, sum(e.course.credits))
            from Enrollment e where e.student.id in :studentIds
            group by e.student.id
            """)
    List<StudentCredits> sumCredits(Collection<String> studentIds);

    long countByCourseId(Long courseId);

    /** @return 실제로 지운 건수. 같은 취소가 동시에 와도 한 요청만 1을 받는다. */
    @Modifying
    @Query("delete from Enrollment e where e.student.id = :studentId and e.course.id = :courseId")
    int deleteByStudentAndCourse(String studentId, Long courseId);
}
