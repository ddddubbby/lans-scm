package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.ServiceDocType;

public record LinkDocRequest(Long id, Integer version, ServiceDocType docType, Long docId,
                             String remark) implements OrderCommand {
}
