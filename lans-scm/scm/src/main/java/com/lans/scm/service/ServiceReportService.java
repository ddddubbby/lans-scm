package com.lans.scm.service;

import com.lans.scm.servicedesk.dto.MonthlyReport;

import java.time.YearMonth;

public interface ServiceReportService {
    /**
     * @param month 格式 YYYY-MM。每次现算,不保存结果
     */
    MonthlyReport monthly(String month);

    /**
     * 按企业现算指定月份报表,不做权限校验;调用方须已校验对应菜单权限
     */
    MonthlyReport computeMonthly(int enterpriseId, YearMonth month);
}
