package com.university.enrollment.course;

import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 모든 강좌의 바뀌지 않는 정보를 메모리에 둔다. 조회가 몰려도 DB 연결을 신청에 남겨 두기 위해서다.
 * 강좌를 추가하거나 고치는 기능을 만들면 변경한 뒤 {@link #refresh()}를 호출해야 한다.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class CourseCatalog implements ApplicationRunner {

    private final CourseRepository courseRepository;
    private volatile List<CourseInfo> courses = List.of();

    CourseCatalog(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    /** 초기 데이터를 만든 뒤에 실행된다. */
    @Override
    public void run(ApplicationArguments args) {
        refresh();
    }

    public void refresh() {
        courses = courseRepository.findAllWithDetails().stream().map(CourseInfo::from).toList();
    }

    /** ID 순으로 정렬된 모든 강좌. */
    List<CourseInfo> courses() {
        return courses;
    }
}
