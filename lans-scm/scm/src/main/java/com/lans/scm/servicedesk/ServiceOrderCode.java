package com.lans.scm.servicedesk;

import java.util.OptionalLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 工单号不存库,由 id 生成
 */
public final class ServiceOrderCode {
    private static final Pattern CODE = Pattern.compile("(?:FW)?([0-9]{1,18})");

    private ServiceOrderCode() {
    }

    public static String format(Long id) {
        return id == null ? null : "FW" + String.format("%08d", id);
    }

    /**
     * 接受 FW 开头的编号或纯数字
     */
    public static OptionalLong parseId(String raw) {
        Matcher matcher = CODE.matcher(ServiceSerialNormalizer.normalize(raw));
        return matcher.matches() ? OptionalLong.of(Long.parseLong(matcher.group(1))) : OptionalLong.empty();
    }
}
