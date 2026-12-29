package com.university.enrollment.common;

import java.util.Locale;

/** 검색어를 LIKE 패턴으로 바꾼다. 쿼리에서는 escape '!'와 함께 쓴다. */
public final class SearchKeyword {

    private SearchKeyword() {
    }

    public static String toPattern(String keyword) {
        String text = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);
        // %와 _를 그대로 두면 모든 글자와 일치하는 기호로 해석된다.
        String escaped = text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }
}
