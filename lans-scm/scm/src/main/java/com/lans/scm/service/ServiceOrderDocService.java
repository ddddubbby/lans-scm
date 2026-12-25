package com.lans.scm.service;

import com.lans.scm.servicedesk.ServiceActor;
import com.lans.scm.servicedesk.ServiceDocType;
import com.lans.scm.servicedesk.dto.*;

import java.util.List;

/**
 * 工单关联现有单据
 */
public interface ServiceOrderDocService {
    /**工单的全部关联,含已撤销。调用方已校验过工单归属*/
    List<DocLinkView> listLinks(long orderId, ServiceActor actor);

    List<DocSearchItem> searchDocs(ServiceDocType docType, String keyword);

    DocDetail docDetail(ServiceDocType docType, long docId);

    long link(LinkDocRequest request);

    long unlink(UnlinkDocRequest request);
}
