package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.ServiceOrderStatus;

import java.util.List;

public record SerialInfo(String serialCode, Long serialProductId, String goodsName, long serviceCount,
                         List<OpenOrder> openOrders) {

    public record OpenOrder(Long id, String code, ServiceOrderStatus status, Integer assigneeId,
                            String assigneeName, Integer customerId, String customerName, String problem) {
    }
}
