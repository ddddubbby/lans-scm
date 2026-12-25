package com.lans.scm.servicedesk;

import com.lans.scm.bean.ServiceDict;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 一个企业的问题标签树
 */
public final class ServiceTagTree {
    public static final int MAX_DEPTH = 3;

    private final Map<Long, ServiceDict> byId;

    public ServiceTagTree(List<ServiceDict> tags) {
        this.byId = tags.stream().filter(t -> t.getType() == ServiceDictType.TAG)
                .collect(Collectors.toMap(ServiceDict::getId, Function.identity()));
    }

    /**
     * 从根到自己;不存在返回空列表
     */
    private List<ServiceDict> chain(long id) {
        List<ServiceDict> chain = new ArrayList<>();
        ServiceDict node = byId.get(id);
        while (node != null && !chain.contains(node)) {
            chain.add(0, node);
            node = byId.get(node.getParentId());
        }
        return chain;
    }

    private int height(long id) {
        return 1 + byId.values().stream()
                .filter(t -> t.getParentId() == id && t.getId() != id)
                .mapToInt(t -> height(t.getId()))
                .max().orElse(0);
    }

    /**
     * 新建(id 为 null)或移动标签时,校验父级
     */
    public void checkParent(Long id, long parentId) {
        if (parentId != 0 && !byId.containsKey(parentId)) {
            throw new ServiceDomainException("父级标签不存在");
        }
        List<ServiceDict> parents = chain(parentId);
        if (id != null && parents.stream().anyMatch(p -> p.getId().equals(id))) {
            throw new ServiceDomainException("不能把标签移到自己或自己的下级");
        }
        int subtree = id == null ? 1 : height(id);
        if (parents.size() + subtree > MAX_DEPTH) {
            throw new ServiceDomainException("问题标签最多 " + MAX_DEPTH + " 级");
        }
    }

    /**
     * 可选的标签:自己和所有父级都启用
     *
     * @return 完整路径快照,例如 "硬件问题 / 电源问题"
     */
    public String selectablePath(long id) {
        List<ServiceDict> chain = chain(id);
        if (chain.isEmpty()) {
            throw new ServiceDomainException("问题标签不存在");
        }
        if (chain.stream().anyMatch(t -> !t.isEnabled())) {
            throw new ServiceDomainException("问题标签已停用，请重新选择");
        }
        return chain.stream().map(ServiceDict::getName).collect(Collectors.joining(" / "));
    }
}
