package com.lans.scm.servicedesk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 三类单据的共同表头
 */
public record DocHeader(Long docId, String code, String customerName, String linkman, String linkphone,
                        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate docDate, BigDecimal amount, String remark) {
}
