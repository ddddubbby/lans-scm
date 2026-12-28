package com.lans.scm.servicedesk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record ShipRequest(Long id, Integer version, String trackingNo, Boolean noExpress,
                          @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime occurTime,
                          String content) implements OrderCommand {
}
