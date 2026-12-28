package com.lans.scm.servicedesk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class MonthlyReport {
    private String month;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime statTime;
    private int totalCount;
    private int unclosedCount;
    private int qualityCount;
    private BigDecimal qualityPct;
    private int trainingCount;
    private BigDecimal trainingPct;
    private int calibrationCount;
    private BigDecimal calibrationPct;
    private int repairCount;
    private BigDecimal repairPct;
    private int partsOrderCount;
    private BigDecimal partsOrderPct;
    private BigDecimal partsQty;
    private int repairRoundCount;
    /**当月没有修好的返修时为 null*/
    private BigDecimal avgRepairHours;
    private List<RepairDetail> repairDetails;
    /**每项指标对应的工单 id,供页面下钻*/
    private Map<String, List<Long>> drillOrderIds;

    public record RepairDetail(Long orderId, String orderCode, String customerName, String serialCode,
                               String goodsName, String assigneeName, int round,
                               @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime receivedTime,
                               @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime repairedTime,
                               BigDecimal hours) {
    }
}
