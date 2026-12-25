package com.lans.scm.servicedesk.dto;

public record UnlinkDocRequest(Long id, Integer version, Long linkId) implements OrderCommand {
}
