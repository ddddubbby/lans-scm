package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.mapper.*;
import com.lans.scm.servicedesk.ServiceDocType;
import com.lans.scm.servicedesk.dto.DocHeader;
import com.lans.scm.servicedesk.dto.DocLine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 只读现有的销售出库单、退货单、换货单。所有读取都限定本企业
 */
@Component
public class ServiceDocReader {
    private static final int SUMMARY_ITEMS = 3;

    @Autowired
    OrdersSaleOutinvMapper outMapper;
    @Autowired
    OrderItemSaleinvoutMapper outItemMapper;
    @Autowired
    OrdersSaleReturnMapper returnMapper;
    @Autowired
    OrderItemSaleReturnMapper returnItemMapper;
    @Autowired
    OrdersExchangeMapper exchangeMapper;
    @Autowired
    OrderItemExchangeMapper exchangeItemMapper;

    public Map<Long, DocHeader> headers(ServiceDocType type, Collection<Long> ids, int enterpriseId) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<DocHeader> headers = switch (type) {
            case SALE_OUT -> outMapper.selectList(new LambdaQueryWrapper<OrdersSaleOutinv>()
                            .eq(OrdersSaleOutinv::getEnterpriseId, enterpriseId)
                            .in(OrdersSaleOutinv::getId, ids))
                    .stream().map(ServiceDocReader::header).toList();
            case RETURN -> returnMapper.selectList(new LambdaQueryWrapper<OrdersSaleReturn>()
                            .eq(OrdersSaleReturn::getEnterpriseId, enterpriseId)
                            .in(OrdersSaleReturn::getId, ids))
                    .stream().map(ServiceDocReader::header).toList();
            case EXCHANGE -> exchangeMapper.selectList(new LambdaQueryWrapper<OrdersExchange>()
                            .eq(OrdersExchange::getEnterpriseId, enterpriseId)
                            .in(OrdersExchange::getId, ids))
                    .stream().map(ServiceDocReader::header).toList();
        };
        return headers.stream().collect(Collectors.toMap(DocHeader::docId, Function.identity()));
    }

    /**按单号或客户名称查,新单在前*/
    public List<DocHeader> search(ServiceDocType type, String keyword, int enterpriseId, int limit) {
        String text = StrUtil.trim(keyword);
        boolean filter = StrUtil.isNotBlank(text);
        String top = "LIMIT " + limit;
        return switch (type) {
            case SALE_OUT -> outMapper.selectList(new LambdaQueryWrapper<OrdersSaleOutinv>()
                            .eq(OrdersSaleOutinv::getEnterpriseId, enterpriseId)
                            .and(filter, w -> w.like(OrdersSaleOutinv::getCode, text)
                                    .or().like(OrdersSaleOutinv::getCustomerName, text))
                            .orderByDesc(OrdersSaleOutinv::getId).last(top))
                    .stream().map(ServiceDocReader::header).toList();
            case RETURN -> returnMapper.selectList(new LambdaQueryWrapper<OrdersSaleReturn>()
                            .eq(OrdersSaleReturn::getEnterpriseId, enterpriseId)
                            .and(filter, w -> w.like(OrdersSaleReturn::getCode, text)
                                    .or().like(OrdersSaleReturn::getCustomerName, text))
                            .orderByDesc(OrdersSaleReturn::getId).last(top))
                    .stream().map(ServiceDocReader::header).toList();
            case EXCHANGE -> exchangeMapper.selectList(new LambdaQueryWrapper<OrdersExchange>()
                            .eq(OrdersExchange::getEnterpriseId, enterpriseId)
                            .and(filter, w -> w.like(OrdersExchange::getCode, text)
                                    .or().like(OrdersExchange::getCustomerName, text))
                            .orderByDesc(OrdersExchange::getId).last(top))
                    .stream().map(ServiceDocReader::header).toList();
        };
    }

    /**
     * 出库单明细表没有 enterpriseId,先按本企业的出库单过滤
     */
    public Map<Long, List<OrderItemSaleOut>> saleOutItems(Collection<Long> docIds, int enterpriseId) {
        Set<Long> owned = headers(ServiceDocType.SALE_OUT, docIds, enterpriseId).keySet();
        if (owned.isEmpty()) {
            return Map.of();
        }
        return outItemMapper.selectList(new LambdaQueryWrapper<OrderItemSaleOut>()
                        .in(OrderItemSaleOut::getOrderId, owned)
                        .orderByAsc(OrderItemSaleOut::getId))
                .stream().collect(Collectors.groupingBy(OrderItemSaleOut::getOrderId));
    }

    public Map<Long, List<DocLine>> lines(ServiceDocType type, Collection<Long> docIds, int enterpriseId) {
        if (docIds.isEmpty()) {
            return Map.of();
        }
        return switch (type) {
            case SALE_OUT -> saleOutItems(docIds, enterpriseId).entrySet().stream().collect(Collectors.toMap(
                    Map.Entry::getKey, e -> e.getValue().stream().map(ServiceDocReader::line).toList()));
            case RETURN -> returnItemMapper.selectList(new LambdaQueryWrapper<OrderItemSaleReturn>()
                            .eq(OrderItemSaleReturn::getEnterpriseId, enterpriseId)
                            .in(OrderItemSaleReturn::getOrderId, docIds)
                            .orderByAsc(OrderItemSaleReturn::getId))
                    .stream().collect(Collectors.groupingBy(OrderItemSaleReturn::getOrderId,
                            Collectors.mapping(ServiceDocReader::line, Collectors.toList())));
            case EXCHANGE -> exchangeItemMapper.selectList(new LambdaQueryWrapper<OrderItemExchange>()
                            .eq(OrderItemExchange::getEnterpriseId, enterpriseId)
                            .in(OrderItemExchange::getOrderId, docIds)
                            .orderByAsc(OrderItemExchange::getId))
                    .stream().collect(Collectors.groupingBy(OrderItemExchange::getOrderId,
                            Collectors.mapping(ServiceDocReader::line, Collectors.toList())));
        };
    }

    /**例如 "30kg 称重传感器×2、电源适配器×1 等 5 项"*/
    public static String summary(List<DocLine> lines) {
        String head = lines.stream().limit(SUMMARY_ITEMS)
                .map(l -> l.goodsName() + "×" + (l.qty() == null ? "0" : l.qty().stripTrailingZeros().toPlainString()))
                .collect(Collectors.joining("、"));
        return lines.size() > SUMMARY_ITEMS ? head + " 等 " + lines.size() + " 项" : head;
    }

    private static DocHeader header(OrdersSaleOutinv d) {
        return new DocHeader(d.getId(), d.getCode(), d.getCustomerName(), null, null,
                date(d.getDbilldate() != null ? d.getDbilldate() : d.getCreateTime()), d.getSum(), null);
    }

    private static DocHeader header(OrdersSaleReturn d) {
        return new DocHeader(d.getId(), d.getCode(), d.getCustomerName(), d.getLinkman(), d.getLinkphone(),
                date(d.getCreateTime()), d.getSum(), d.getReason());
    }

    private static DocHeader header(OrdersExchange d) {
        return new DocHeader(d.getId(), d.getCode(), d.getCustomerName(), d.getLinkman(), d.getLinkphone(),
                date(d.getCreateTime()), d.getSum(), d.getReason());
    }

    private static DocLine line(OrderItemSaleOut i) {
        return new DocLine(i.getGoodsName(), i.getGoodsSpec(), i.getGoodsUnit(), i.getInvOutCount(), i.getPrice(),
                i.getSum(), i.getSerialCodes(), i.getReturnCount() == null ? BigDecimal.ZERO : i.getReturnCount(),
                null, null);
    }

    private static DocLine line(OrderItemSaleReturn i) {
        return new DocLine(i.getGoodsName(), i.getGoodsSpec(), i.getGoodsUnit(), i.getCount(), i.getPrice(),
                i.getSum(), i.getSerialCodes(), null, null, null);
    }

    private static DocLine line(OrderItemExchange i) {
        return new DocLine(i.getGoodsName(), i.getGoodsSpec(), i.getGoodsUnit(), i.getCount(), i.getPrice(),
                i.getSum(), i.getSerialCode(), null, i.getOldGoodsName(), i.getOldSerialCode());
    }

    private static LocalDate date(Date value) {
        // DATE 列可能读成 java.sql.Date,它不支持 toInstant
        return value == null ? null
                : new java.util.Date(value.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
