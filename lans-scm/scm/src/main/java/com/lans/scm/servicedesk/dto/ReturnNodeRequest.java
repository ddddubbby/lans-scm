package com.lans.scm.servicedesk.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.servicedesk.ServiceReturnNode;

import java.time.LocalDateTime;
import java.util.List;

public record ReturnNodeRequest(Long id, Integer version, ServiceReturnNode node, String trackingNo,
                                Boolean noExpress,
                                @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime occurTime,
                                String content, List<String> images) implements OrderCommand {
}
