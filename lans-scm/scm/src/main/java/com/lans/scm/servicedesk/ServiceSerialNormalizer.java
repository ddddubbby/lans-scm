package com.lans.scm.servicedesk;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 机器号统一格式:全角转半角、去掉所有空白、字母转大写。保存和查询用同一个函数
 */
public final class ServiceSerialNormalizer {
    private static final Pattern BLANK = Pattern.compile("[\\p{IsWhite_Space}\\u200B\\uFEFF]+");

    private ServiceSerialNormalizer() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder half = new StringBuilder(raw.length());
        raw.codePoints().forEach(c -> half.appendCodePoint(c >= 0xFF01 && c <= 0xFF5E ? c - 0xFEE0 : c));
        return BLANK.matcher(half).replaceAll("").toUpperCase(Locale.ROOT);
    }
}
