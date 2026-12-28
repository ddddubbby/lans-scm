package com.lans.scm.servicedesk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.servicedesk.ServiceDocType;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * linkedOrderId 不为空表示单据已关联到该工单
 */
public record DocSearchItem(ServiceDocType docType, Long docId, String code, String customerName,
                            @JsonFormat(pattern = "yyyy-MM-dd") LocalDate docDate, BigDecimal amount,
                            String itemSummary, Long linkedOrderId, String linkedOrderCode) {
}
