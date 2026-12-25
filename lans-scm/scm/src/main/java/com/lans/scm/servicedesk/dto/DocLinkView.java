package com.lans.scm.servicedesk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.lans.scm.bean.ServiceOrderDoc;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 关联行加单据信息。原单据已被删除时,单据字段为空,仍保留单号
 *
 * @param paidPartsQty 只有销售出库单有
 */
public record DocLinkView(@JsonUnwrapped ServiceOrderDoc link, String customerName,
                          @JsonFormat(pattern = "yyyy-MM-dd") LocalDate docDate, BigDecimal amount,
                          String itemSummary, BigDecimal paidPartsQty) {
}
