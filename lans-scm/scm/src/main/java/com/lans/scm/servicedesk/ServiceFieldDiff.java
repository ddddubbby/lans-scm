package com.lans.scm.servicedesk;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 处理记录里的"改前 → 改后"
 */
public final class ServiceFieldDiff {
    private final List<String> changes = new ArrayList<>();

    public ServiceFieldDiff add(String label, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            changes.add(label + "：" + text(before) + " → " + text(after));
        }
        return this;
    }

    public boolean isEmpty() {
        return changes.isEmpty();
    }

    @Override
    public String toString() {
        return String.join("；", changes);
    }

    private static String text(Object value) {
        if (value == null) {
            return "（空）";
        }
        if (value instanceof Boolean flag) {
            return flag ? "是" : "否";
        }
        return value.toString();
    }
}
