package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.ServiceWarranty;

import java.math.BigDecimal;

/**
 * 暂存总结和关闭,按整张表单提交:文字、标签、费用省略即清空;4 个统计项省略表示不改
 */
public record SummaryRequest(Long id, Integer version, String faultCause, String summary, Long tagId,
                             Boolean statQuality, Boolean statTraining, Boolean statCalibration, Boolean statRepair,
                             ServiceWarranty warranty, BigDecimal feeAmount,
                             String feeRemark) implements OrderCommand {
}
