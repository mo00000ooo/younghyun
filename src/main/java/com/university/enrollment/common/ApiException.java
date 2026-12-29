package com.university.enrollment.common;

/** 규칙에 따라 요청을 거절할 때 던진다. 트랜잭션 안에서 던지면 변경이 모두 취소된다. */
public class ApiException extends RuntimeException {

    private final ErrorCode code;

    public ApiException(ErrorCode code) {
        super(code.message());
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
