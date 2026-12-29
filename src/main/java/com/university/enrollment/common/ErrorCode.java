package com.university.enrollment.common;

import org.springframework.http.HttpStatus;

/** 메시지와 상태 코드는 docs/API.md의 에러 표와 같아야 한다. */
public enum ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "사용자 정보가 없거나 올바르지 않습니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "이 기능을 사용할 권한이 없습니다."),
    STUDENT_NOT_FOUND(HttpStatus.NOT_FOUND, "등록되지 않은 학번입니다."),
    COURSE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 강좌입니다."),
    PROFESSOR_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 교수입니다."),
    DEPARTMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 학과입니다."),
    ENROLLMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "신청하지 않은 강좌입니다."),
    ENDPOINT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 주소입니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 메서드입니다."),
    ALREADY_ENROLLED(HttpStatus.CONFLICT, "이미 신청한 강좌입니다."),
    CREDIT_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "최대 18학점까지 신청할 수 있습니다."),
    TIME_CONFLICT(HttpStatus.CONFLICT, "이미 신청한 강좌와 시간이 겹칩니다."),
    COURSE_FULL(HttpStatus.CONFLICT, "정원이 모두 찼습니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content-Type은 application/json이어야 합니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버에서 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}
