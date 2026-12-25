package com.lans.scm.servicedesk.dto;

import java.util.List;

public record ProcessRequest(Long id, Integer version, String content, List<String> images) implements OrderCommand {
}
