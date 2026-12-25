package com.lans.scm.service;

import com.lans.scm.servicedesk.dto.MonthlyReport;

public interface ServiceReportService {
    /**
     * @param month 格式 YYYY-MM。每次现算,不保存结果
     */
    MonthlyReport monthly(String month);
}
