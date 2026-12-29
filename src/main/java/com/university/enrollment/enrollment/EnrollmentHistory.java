package com.university.enrollment.enrollment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;

/** 신청과 취소의 기록. 추가만 하고 고치거나 지우지 않는다. */
@Entity
public class EnrollmentHistory {

    public enum Action {
        ENROLLED, CANCELLED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @Column(nullable = false)
    private String studentId;

    @Column(nullable = false)
    private Long courseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Action action;

    @Column(nullable = false)
    private Instant occurredAt;

    protected EnrollmentHistory() {
    }

    public EnrollmentHistory(String studentId, Long courseId, Action action, Instant occurredAt) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.action = action;
        this.occurredAt = occurredAt;
    }

    public Action getAction() {
        return action;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
