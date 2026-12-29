package com.university.enrollment.common;

/** 목록 API가 함께 쓰는 페이지 기준. */
public final class PageLimits {

    public static final String DEFAULT_PAGE = "0";
    public static final String DEFAULT_SIZE = "20";
    public static final int MAX_PAGE = 1_000_000;
    public static final int MAX_SIZE = 100;

    private PageLimits() {
    }
}
