package com.lans.scm.servicedesk;

import java.util.EnumSet;
import java.util.Set;

/**
 * 返厂节点,声明顺序就是流转顺序
 */
public enum ServiceReturnNode {
    WAITING("待寄回"),
    TRANSIT("在途"),
    RECEIVED("已签收"),
    REPAIRED("已修好"),
    SENT("已发走");

    public final String label;

    ServiceReturnNode(String label) {
        this.label = label;
    }

    /**
     * 允许前进到的节点。客户送上门时可从待寄回直接到已签收
     */
    public Set<ServiceReturnNode> nextNodes() {
        return switch (this) {
            case WAITING -> EnumSet.of(TRANSIT, RECEIVED);
            case TRANSIT -> EnumSet.of(RECEIVED);
            case RECEIVED -> EnumSet.of(REPAIRED);
            case REPAIRED -> EnumSet.of(SENT);
            case SENT -> EnumSet.noneOf(ServiceReturnNode.class);
        };
    }
}
