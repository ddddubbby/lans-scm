package com.lans.scm.servicedesk;

import com.lans.scm.bean.ServiceRecord;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 一轮返厂里每个已到过节点的发生时间,取每个节点最后一次登记
 */
public final class ServiceReturnTimeline {
    private final Map<ServiceReturnNode, LocalDateTime> times = new EnumMap<>(ServiceReturnNode.class);

    public static ServiceReturnTimeline of(List<ServiceRecord> records, int round) {
        ServiceReturnTimeline timeline = new ServiceReturnTimeline();
        records.stream()
                .filter(r -> r.getNode() != null && r.getAction() != ServiceAction.VOID_ROUND
                        && r.getRound() != null && r.getRound() == round)
                .sorted(Comparator.comparing(ServiceRecord::getId))
                .forEach(r -> timeline.times.put(r.getNode(), r.getOccurTime()));
        return timeline;
    }

    /**
     * 校验能否登记 target,并校验发生时间
     *
     * @return true 表示节点前进;false 表示重登已到过的节点(更正,不回退当前节点)
     */
    public boolean checkRegistration(ServiceReturnNode current, ServiceReturnNode target,
                                     LocalDateTime occurTime, LocalDateTime now) {
        boolean advance = current.nextNodes().contains(target);
        if (!advance && !times.containsKey(target)) {
            throw new ServiceDomainException("当前节点是「" + current.label + "」，不能登记「" + target.label + "」");
        }
        if (occurTime.isAfter(now)) {
            throw new ServiceDomainException("发生时间不能晚于当前时间");
        }
        times.forEach((node, time) -> {
            if (node.ordinal() < target.ordinal() && occurTime.isBefore(time)) {
                throw new ServiceDomainException("发生时间不能早于「" + node.label + "」的时间");
            }
            if (node.ordinal() > target.ordinal() && occurTime.isAfter(time)) {
                throw new ServiceDomainException("发生时间不能晚于「" + node.label + "」的时间");
            }
        });
        return advance;
    }
}
