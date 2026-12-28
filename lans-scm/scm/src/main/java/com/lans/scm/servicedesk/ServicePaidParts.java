package com.lans.scm.servicedesk;

import com.lans.scm.bean.OrderItemSaleOut;

import java.math.BigDecimal;
import java.util.List;

/**
 * 收费配件:单价大于 0 且扣掉退货后还有数量的出库明细
 */
public final class ServicePaidParts {
    private ServicePaidParts() {
    }

    public static BigDecimal paidQty(List<OrderItemSaleOut> items) {
        return items.stream()
                .filter(i -> i.getPrice() != null && i.getPrice().signum() > 0)
                .map(i -> orZero(i.getInvOutCount()).subtract(orZero(i.getReturnCount())).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
