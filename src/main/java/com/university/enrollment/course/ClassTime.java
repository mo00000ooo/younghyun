package com.university.enrollment.course;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.Locale;

/** 강의가 열리는 요일과 시각. 종료 시각은 포함하지 않는다. */
@Embeddable
public record ClassTime(
        @Enumerated(EnumType.STRING) @Column(name = "day_of_week", nullable = false) DayOfWeek day,
        @Column(name = "start_time", nullable = false) LocalTime start,
        @Column(name = "end_time", nullable = false) LocalTime end) {

    static final Comparator<ClassTime> WEEKLY_ORDER =
            Comparator.comparing(ClassTime::day).thenComparing(ClassTime::start);

    /** 앞 강의가 끝나는 시각에 시작하는 강의는 겹치지 않는다. */
    public boolean overlaps(ClassTime other) {
        return day == other.day && start.isBefore(other.end) && other.start.isBefore(end);
    }

    String label() {
        return day.getDisplayName(TextStyle.SHORT, Locale.KOREAN) + " " + start + "-" + end;
    }
}
