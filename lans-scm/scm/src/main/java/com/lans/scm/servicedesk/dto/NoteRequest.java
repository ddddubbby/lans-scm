package com.lans.scm.servicedesk.dto;

public record NoteRequest(Long id, Integer version, String content) implements OrderCommand {
}
