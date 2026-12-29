package com.university.enrollment.common;

import java.util.Locale;

/** 목록 API가 함께 쓰는 검색어 처리. */
public final class SearchKeyword {

    private SearchKeyword() {
    }

    /** 앞뒤 공백과 대소문자 차이를 없앤다. 검색어가 없으면 빈 문자열이다. */
    public static String normalize(String keyword) {
        return keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);
    }

    /** 검색어를 LIKE 패턴으로 바꾼다. 쿼리에서는 escape '!'와 함께 쓴다. */
    public static String toPattern(String keyword) {
        String text = normalize(keyword);
        // %와 _를 그대로 두면 모든 글자와 일치하는 기호로 해석된다.
        String escaped = text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }
}
