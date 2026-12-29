package com.university.enrollment.common;

public record ErrorResponse(String code, String message) {

    static ErrorResponse from(ErrorCode code) {
        return new ErrorResponse(code.name(), code.message());
    }
}
