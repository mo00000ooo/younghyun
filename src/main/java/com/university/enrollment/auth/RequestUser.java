package com.university.enrollment.auth;

/** 요청을 보낸 사용자. id는 역할에 따라 학번, 교번, 직원 번호다. */
public record RequestUser(String id, Role role) {
}
