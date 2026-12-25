package com.lans.scm.servicedesk;

public enum ServiceType {
    KNOWLEDGE("知识和技术服务"),
    REPAIR("产品诊断维修"),
    COMPLAINT("客户投诉");

    public final String label;

    ServiceType(String label) {
        this.label = label;
    }
}
