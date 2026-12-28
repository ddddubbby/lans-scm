package com.lans.scm.servicedesk;

/**
 * 请求里的文字字段:去首尾空白,空白视为没填,超长拒绝
 */
public final class ServiceText {
    public static final int LONG = 2000;

    private ServiceText() {
    }

    public static String optional(String value, String label, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.strip();
        if (text.codePointCount(0, text.length()) > max) {
            throw new ServiceDomainException(label + "不能超过 " + max + " 个字");
        }
        return text;
    }

    public static String required(String value, String label, int max) {
        String text = optional(value, label, max);
        if (text == null) {
            throw new ServiceDomainException("请填写" + label);
        }
        return text;
    }
}
