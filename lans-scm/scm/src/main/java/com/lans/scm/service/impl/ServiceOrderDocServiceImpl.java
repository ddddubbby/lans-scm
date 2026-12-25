package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.OrderItemSaleOut;
import com.lans.scm.bean.ServiceOrderDoc;
import com.lans.scm.mapper.ServiceOrderDocMapper;
import com.lans.scm.service.ServiceOrderDocService;
import com.lans.scm.servicedesk.*;
import com.lans.scm.servicedesk.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ServiceOrderDocServiceImpl implements ServiceOrderDocService {
    private static final int SEARCH_LIMIT = 30;

    @Autowired
    ServicePermissionGuard guard;
    @Autowired
    ServiceOrderTransitions transitions;
    @Autowired
    ServiceDocReader docReader;
    @Autowired
    ServiceOrderDocMapper docMapper;

    @Override
    public List<DocLinkView> listLinks(long orderId, ServiceActor actor) {
        List<ServiceOrderDoc> links = docMapper.selectList(new LambdaQueryWrapper<ServiceOrderDoc>()
                .eq(ServiceOrderDoc::getEnterpriseId, actor.enterpriseId())
                .eq(ServiceOrderDoc::getOrderId, orderId)
                .orderByAsc(ServiceOrderDoc::getId));
        Map<ServiceDocType, List<Long>> ids = links.stream().collect(Collectors.groupingBy(
                ServiceOrderDoc::getDocType, Collectors.mapping(ServiceOrderDoc::getDocId, Collectors.toList())));

        Map<ServiceDocType, Map<Long, DocHeader>> headers = new EnumMap<>(ServiceDocType.class);
        Map<ServiceDocType, Map<Long, List<DocLine>>> lines = new EnumMap<>(ServiceDocType.class);
        ids.forEach((type, typeIds) -> {
            headers.put(type, docReader.headers(type, typeIds, actor.enterpriseId()));
            lines.put(type, docReader.lines(type, typeIds, actor.enterpriseId()));
        });
        Map<Long, List<OrderItemSaleOut>> saleOut = docReader.saleOutItems(
                ids.getOrDefault(ServiceDocType.SALE_OUT, List.of()), actor.enterpriseId());

        return links.stream().map(link -> {
            DocHeader header = headers.get(link.getDocType()).get(link.getDocId());
            if (header == null) {
                return new DocLinkView(link, null, null, null, null, null);
            }
            return new DocLinkView(link, header.customerName(), header.docDate(), header.amount(),
                    ServiceDocReader.summary(lines.get(link.getDocType()).getOrDefault(link.getDocId(), List.of())),
                    link.getDocType() == ServiceDocType.SALE_OUT
                            ? ServicePaidParts.paidQty(saleOut.getOrDefault(link.getDocId(), List.of())) : null);
        }).toList();
    }

    @Override
    public List<DocSearchItem> searchDocs(ServiceDocType docType, String keyword) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        List<DocHeader> headers = docReader.search(docType, keyword, actor.enterpriseId(), SEARCH_LIMIT);
        if (headers.isEmpty()) {
            return List.of();
        }
        List<Long> docIds = headers.stream().map(DocHeader::docId).toList();
        Map<Long, List<DocLine>> lines = docReader.lines(docType, docIds, actor.enterpriseId());
        Map<Long, Long> linkedOrders = docMapper.selectList(activeLinks(actor, docType)
                        .in(ServiceOrderDoc::getDocId, docIds))
                .stream().collect(Collectors.toMap(ServiceOrderDoc::getDocId, ServiceOrderDoc::getOrderId));
        return headers.stream().map(h -> new DocSearchItem(docType, h.docId(), h.code(), h.customerName(),
                h.docDate(), h.amount(), ServiceDocReader.summary(lines.getOrDefault(h.docId(), List.of())),
                linkedOrders.get(h.docId()), ServiceOrderCode.format(linkedOrders.get(h.docId())))).toList();
    }

    @Override
    public DocDetail docDetail(ServiceDocType docType, long docId) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        DocHeader header = requireDoc(docType, docId, actor);
        return new DocDetail(docType, header,
                docReader.lines(docType, List.of(docId), actor.enterpriseId()).getOrDefault(docId, List.of()));
    }

    @Override
    @Transactional
    public long link(LinkDocRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.LINK_DOC, request, actor, null);
        if (request.docType() == null || request.docId() == null) {
            throw new ServiceDomainException("请选择要关联的单据");
        }
        DocHeader header = requireDoc(request.docType(), request.docId(), actor);
        String remark = ServiceText.optional(request.remark(), "备注", 255);
        transitions.commit(transition);

        ServiceOrderDoc link = new ServiceOrderDoc();
        link.setEnterpriseId(actor.enterpriseId());
        link.setOrderId(request.id());
        link.setDocType(request.docType());
        link.setDocId(request.docId());
        link.setDocCode(header.code());
        link.setRemark(remark);
        link.setCreateBy(actor.name());
        link.setCreateTime(ServiceClock.now());
        try {
            docMapper.insert(link);
        } catch (DuplicateKeyException e) {
            throw alreadyLinked(request, actor);
        }
        String content = "关联" + request.docType().label + " " + header.code();
        transitions.addRecord(transition, remark == null ? content : content + "\n" + remark);
        return request.id();
    }

    /**加共享锁读最新数据:占用这张单据的关联可能是本事务开始之后才提交的*/
    private ServiceDomainException alreadyLinked(LinkDocRequest request, ServiceActor actor) {
        ServiceOrderDoc existing = docMapper.selectOne(activeLinks(actor, request.docType())
                .eq(ServiceOrderDoc::getDocId, request.docId())
                .last("LOCK IN SHARE MODE"));
        String owner = existing == null ? "其他工单" : "工单 " + ServiceOrderCode.format(existing.getOrderId());
        return new ServiceDomainException("该单据已关联到" + owner + "，请先撤销原关联");
    }

    @Override
    @Transactional
    public long unlink(UnlinkDocRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.UNLINK_DOC, request, actor, null);
        ServiceOrderDoc link = request.linkId() == null ? null : docMapper.selectOne(
                new LambdaQueryWrapper<ServiceOrderDoc>()
                        .eq(ServiceOrderDoc::getId, request.linkId())
                        .eq(ServiceOrderDoc::getEnterpriseId, actor.enterpriseId())
                        .eq(ServiceOrderDoc::getOrderId, request.id())
                        .eq(ServiceOrderDoc::isRevoked, false));
        if (link == null) {
            throw new ServiceDomainException("关联不存在或已撤销");
        }
        transitions.commit(transition);
        docMapper.update(null, new LambdaUpdateWrapper<ServiceOrderDoc>()
                .set(ServiceOrderDoc::isRevoked, true)
                .set(ServiceOrderDoc::getRevokeBy, actor.name())
                .set(ServiceOrderDoc::getRevokeTime, ServiceClock.now())
                .eq(ServiceOrderDoc::getId, link.getId())
                .eq(ServiceOrderDoc::getEnterpriseId, actor.enterpriseId()));
        transitions.addRecord(transition, "撤销关联" + link.getDocType().label + " " + link.getDocCode());
        return request.id();
    }

    private DocHeader requireDoc(ServiceDocType docType, long docId, ServiceActor actor) {
        DocHeader header = docReader.headers(docType, List.of(docId), actor.enterpriseId()).get(docId);
        if (header == null) {
            throw new ServiceDomainException("单据不存在");
        }
        return header;
    }

    private static LambdaQueryWrapper<ServiceOrderDoc> activeLinks(ServiceActor actor, ServiceDocType docType) {
        return new LambdaQueryWrapper<ServiceOrderDoc>()
                .eq(ServiceOrderDoc::getEnterpriseId, actor.enterpriseId())
                .eq(ServiceOrderDoc::getDocType, docType)
                .eq(ServiceOrderDoc::isRevoked, false);
    }
}
