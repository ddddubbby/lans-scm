package com.lans.scm.servicedesk;

public enum ServiceDocType {
    SALE_OUT("销售出库单"),
    RETURN("退货单"),
    EXCHANGE("换货单");

    public final String label;

    ServiceDocType(String label) {
        this.label = label;
    }
}
