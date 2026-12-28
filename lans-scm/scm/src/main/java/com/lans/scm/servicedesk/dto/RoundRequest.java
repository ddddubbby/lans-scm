package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.LogisticsKind;

import java.time.LocalDate;

/**
 * 再来一轮(寄件带 dueDate)和作废当前轮(content 是原因)
 */
public record RoundRequest(Long id, Integer version, LogisticsKind type, LocalDate dueDate,
                           String content) implements OrderCommand {
}
