package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.ServiceDocType;

import java.util.List;

public record DocDetail(ServiceDocType docType, DocHeader header, List<DocLine> items) {
}
