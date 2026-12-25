package com.lans.scm.servicedesk.dto;

public record AssignRequest(Long id, Integer version, Integer assigneeId, String content) implements OrderCommand {
}
