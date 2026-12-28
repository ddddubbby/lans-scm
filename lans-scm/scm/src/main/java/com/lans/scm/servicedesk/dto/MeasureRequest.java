package com.lans.scm.servicedesk.dto;

import java.time.LocalDate;

public record MeasureRequest(Long id, Integer version, Long measureId, LocalDate dueDate,
                             String content) implements OrderCommand {
}
