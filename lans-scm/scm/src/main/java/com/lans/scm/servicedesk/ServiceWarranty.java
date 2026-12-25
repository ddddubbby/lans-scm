package com.lans.scm.servicedesk;

public enum ServiceWarranty {
    IN("保修内"),
    OUT("保修外");

    public final String label;

    ServiceWarranty(String label) {
        this.label = label;
    }
}
