package com.lans.scm.servicedesk;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

/**
 * 模块内所有时间都按 GMT+8,精确到秒(MySQL DATETIME 会把毫秒四舍五入)
 */
public final class ServiceClock {
    private static final ZoneOffset ZONE = ZoneOffset.ofHours(8);

    private ServiceClock() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE).truncatedTo(ChronoUnit.SECONDS);
    }

    public static LocalDate today() {
        return now().toLocalDate();
    }
}
