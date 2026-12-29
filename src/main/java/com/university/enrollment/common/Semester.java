package com.university.enrollment.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 이번 학기. 학사 일정을 알 수 없으므로 날짜로 계산하지 않고 설정값을 쓴다. */
@ConfigurationProperties("enrollment.semester")
public record Semester(int year, int term) {

    public String label() {
        return year + "-" + term;
    }
}
