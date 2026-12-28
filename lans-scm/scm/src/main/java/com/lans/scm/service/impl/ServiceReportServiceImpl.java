package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.mapper.ServiceOrderDocMapper;
import com.lans.scm.mapper.ServiceOrderMapper;
import com.lans.scm.mapper.ServiceRecordMapper;
import com.lans.scm.service.ServiceReportService;
import com.lans.scm.servicedesk.*;
import com.lans.scm.servicedesk.dto.MonthlyReport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ServiceReportServiceImpl implements ServiceReportService {
    @Autowired
    ServicePermissionGuard guard;
    @Autowired
    ServiceOrderMapper orderMapper;
    @Autowired
    ServiceRecordMapper recordMapper;
    @Autowired
    ServiceOrderDocMapper docMapper;
    @Autowired
    ServiceDocReader docReader;

    @Override
    @Transactional(readOnly = true)
    public MonthlyReport monthly(String month) {
        ServiceActor actor = guard.require(ServiceMenu.REPORT);
        return computeMonthly(actor.enterpriseId(), parse(month));
    }

    @Override
    @Transactional(readOnly = true)
    public MonthlyReport computeMonthly(int enterpriseId, YearMonth yearMonth) {
        LocalDateTime start = yearMonth.atDay(1).atStartOfDay();
        LocalDateTime end = yearMonth.plusMonths(1).atDay(1).atStartOfDay();

        List<ServiceOrder> monthOrders = orderMapper.selectList(new LambdaQueryWrapper<ServiceOrder>()
                .eq(ServiceOrder::getEnterpriseId, enterpriseId)
                .ge(ServiceOrder::getCreateTime, start)
                .lt(ServiceOrder::getCreateTime, end)
                .orderByAsc(ServiceOrder::getId));
        List<ServiceRecord> returnRecords = returnRecords(enterpriseId, start, end);
        Map<Long, ServiceOrder> repairOrders = returnRecords.isEmpty() ? Map.of()
                : orderMapper.selectList(new LambdaQueryWrapper<ServiceOrder>()
                        .eq(ServiceOrder::getEnterpriseId, enterpriseId)
                        .in(ServiceOrder::getId, returnRecords.stream().map(ServiceRecord::getOrderId).distinct().toList()))
                .stream().collect(Collectors.toMap(ServiceOrder::getId, Function.identity()));

        return ServiceMonthlyReportCalculator.calculate(yearMonth, ServiceClock.now(), monthOrders,
                outItems(enterpriseId, monthOrders), returnRecords, repairOrders);
    }

    /**当月工单挂着的未撤销出库单的明细,按工单分组*/
    private Map<Long, List<OrderItemSaleOut>> outItems(int enterpriseId, List<ServiceOrder> monthOrders) {
        if (monthOrders.isEmpty()) {
            return Map.of();
        }
        List<ServiceOrderDoc> links = docMapper.selectList(new LambdaQueryWrapper<ServiceOrderDoc>()
                .eq(ServiceOrderDoc::getEnterpriseId, enterpriseId)
                .eq(ServiceOrderDoc::getDocType, ServiceDocType.SALE_OUT)
                .eq(ServiceOrderDoc::isRevoked, false)
                .in(ServiceOrderDoc::getOrderId, monthOrders.stream().map(ServiceOrder::getId).toList()));
        Map<Long, List<OrderItemSaleOut>> byDoc = docReader.saleOutItems(
                links.stream().map(ServiceOrderDoc::getDocId).toList(), enterpriseId);
        Map<Long, List<OrderItemSaleOut>> byOrder = new HashMap<>();
        links.forEach(link -> byOrder.computeIfAbsent(link.getOrderId(), id -> new ArrayList<>())
                .addAll(byDoc.getOrDefault(link.getDocId(), List.of())));
        return byOrder;
    }

    /**
     * 当月有"已修好"记录的工单的全部返厂记录。是否算进当月由计算器按每轮最后一条判断
     */
    private List<ServiceRecord> returnRecords(int enterpriseId, LocalDateTime start, LocalDateTime end) {
        List<Long> orderIds = recordMapper.selectList(new LambdaQueryWrapper<ServiceRecord>()
                        .eq(ServiceRecord::getEnterpriseId, enterpriseId)
                        .eq(ServiceRecord::getNode, ServiceReturnNode.REPAIRED)
                        .eq(ServiceRecord::getAction, ServiceAction.RETURN_NODE)
                        .ge(ServiceRecord::getOccurTime, start)
                        .lt(ServiceRecord::getOccurTime, end))
                .stream().map(ServiceRecord::getOrderId).distinct().toList();
        if (orderIds.isEmpty()) {
            return List.of();
        }
        return recordMapper.selectList(new LambdaQueryWrapper<ServiceRecord>()
                .eq(ServiceRecord::getEnterpriseId, enterpriseId)
                .in(ServiceRecord::getOrderId, orderIds)
                .in(ServiceRecord::getAction, ServiceAction.RETURN_NODE, ServiceAction.VOID_ROUND)
                .isNotNull(ServiceRecord::getNode));
    }

    private static YearMonth parse(String month) {
        try {
            return YearMonth.parse(month == null ? "" : month);
        } catch (DateTimeParseException e) {
            throw new ServiceDomainException("月份格式应为 YYYY-MM");
        }
    }
}
