package com.university.enrollment.seed;

import com.university.enrollment.course.ClassTime;
import com.university.enrollment.course.Course;
import com.university.enrollment.professor.Professor;
import com.university.enrollment.seed.SeedVocabulary.DepartmentSeed;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 학과 하나의 강좌를 만든다. 교수가 같은 시간에 두 강좌를 맡지 않게 한다. */
class CourseFactory {

    private static final int LECTURE_SECTIONS = 3;
    private static final int SEMINARS = 4;
    private static final int SPECIAL_LECTURES = 2;

    private static final List<List<DayOfWeek>> LECTURE_DAYS = List.of(
            List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
            List.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
            List.of(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY));
    private static final List<LocalTime> LECTURE_STARTS = List.of(
            LocalTime.of(9, 0), LocalTime.of(10, 30), LocalTime.of(13, 0), LocalTime.of(14, 30), LocalTime.of(16, 0));

    private final Random random;
    private final List<Professor> professors;
    private final Map<String, List<ClassTime>> busyTimes = new HashMap<>();
    private final List<Course> courses = new ArrayList<>();
    private final DepartmentSeed seed;

    CourseFactory(Random random, DepartmentSeed seed, List<Professor> professors) {
        this.random = random;
        this.seed = seed;
        this.professors = professors;
    }

    List<Course> create() {
        List<String> topics = seed.topics();
        for (int i = 0; i < topics.size(); i++) {
            for (int section = 1; section <= LECTURE_SECTIONS; section++) {
                add(101 + i, section, topics.get(i), 3, 30 + 10 * random.nextInt(3));
            }
        }
        for (int i = 0; i < SPECIAL_LECTURES; i++) {
            add(301 + i, 1, topics.get(SEMINARS + i) + " 특강", 2, 30);
        }
        for (int i = 0; i < SEMINARS; i++) {
            add(401 + i, 1, topics.get(i) + " 세미나", 1, 20);
        }
        return courses;
    }

    private void add(int number, int section, String name, int credits, int capacity) {
        Professor professor = professors.get(courses.size() % professors.size());
        List<ClassTime> busy = busyTimes.computeIfAbsent(professor.getId(), id -> new ArrayList<>());
        List<ClassTime> times = pickTimes(credits);
        while (overlapsAny(times, busy)) {
            times = pickTimes(credits);
        }
        busy.addAll(times);
        courses.add(new Course(
                seed.code() + number, "%02d".formatted(section), name, credits, capacity, professor, times));
    }

    /** 1학점을 일주일에 1시간으로 본다. 3학점은 90분씩 두 번으로 나눈다. */
    private List<ClassTime> pickTimes(int credits) {
        if (credits == 3) {
            LocalTime start = pick(LECTURE_STARTS);
            return pick(LECTURE_DAYS).stream()
                    .map(day -> new ClassTime(day, start, start.plusMinutes(90)))
                    .toList();
        }
        DayOfWeek day = DayOfWeek.of(1 + random.nextInt(5));
        LocalTime start = LocalTime.of(9 + random.nextInt(8), 0);
        return List.of(new ClassTime(day, start, start.plusHours(credits)));
    }

    private boolean overlapsAny(List<ClassTime> times, List<ClassTime> busy) {
        return times.stream().anyMatch(time -> busy.stream().anyMatch(time::overlaps));
    }

    private <T> T pick(List<T> values) {
        return values.get(random.nextInt(values.size()));
    }
}
