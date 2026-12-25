package com.lans.scm.servicedesk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 只接受 JPEG 和 PNG,按文件头判断,不看扩展名和声明的类型
 */
public final class ServiceImageValidator {
    public static final int MAX_COUNT = 6;
    public static final int MAX_BYTES = 500 * 1024;

    private static final int MAX_BASE64_LENGTH = (MAX_BYTES + 2) / 3 * 4;
    private static final Pattern DATA_URL_PREFIX = Pattern.compile("^data:image/[a-zA-Z0-9.+-]+;base64,");
    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private ServiceImageValidator() {
    }

    /**
     * @return 归一化后的 data URL 列表
     */
    public static List<String> validate(List<String> images) {
        if (images == null || images.isEmpty()) {
            return List.of();
        }
        if (images.size() > MAX_COUNT) {
            throw new ServiceDomainException("每条记录最多 " + MAX_COUNT + " 张图片");
        }
        List<String> result = new ArrayList<>(images.size());
        for (int i = 0; i < images.size(); i++) {
            result.add(normalize(images.get(i), "第 " + (i + 1) + " 张图片"));
        }
        return result;
    }

    private static String normalize(String image, String label) {
        if (image == null || image.isBlank()) {
            throw new ServiceDomainException(label + "是空的");
        }
        String base64 = DATA_URL_PREFIX.matcher(image.strip()).replaceFirst("");
        if (base64.length() > MAX_BASE64_LENGTH) {
            throw tooLarge(label);
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            throw new ServiceDomainException(label + "内容无法解析");
        }
        if (bytes.length > MAX_BYTES) {
            throw tooLarge(label);
        }
        String mime = startsWith(bytes, JPEG_MAGIC) ? "image/jpeg" : startsWith(bytes, PNG_MAGIC) ? "image/png" : null;
        if (mime == null) {
            throw new ServiceDomainException(label + "不是 JPEG 或 PNG 图片");
        }
        return "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }

    private static ServiceDomainException tooLarge(String label) {
        return new ServiceDomainException(label + "超过 500KB");
    }

    private static boolean startsWith(byte[] bytes, byte[] magic) {
        return bytes.length >= magic.length && Arrays.equals(bytes, 0, magic.length, magic, 0, magic.length);
    }
}
