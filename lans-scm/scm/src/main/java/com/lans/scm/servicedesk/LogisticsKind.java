package com.lans.scm.servicedesk;

/**
 * 物流轮次类型。处理记录没有单独的类型列:返厂记录一定带 node,寄件记录不带 node
 */
public enum LogisticsKind {
    SHIP("寄件"),
    RETURN("返厂");

    public final String label;

    LogisticsKind(String label) {
        this.label = label;
    }
}
