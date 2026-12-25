package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.ServiceOrder;
import com.lans.scm.bean.ServiceRecord;
import com.lans.scm.mapper.ServiceOrderMapper;
import com.lans.scm.mapper.ServiceRecordMapper;
import com.lans.scm.servicedesk.*;
import com.lans.scm.servicedesk.dto.OrderCommand;
import com.alibaba.fastjson.JSON;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

/**
 * 工单的读取、状态校验、乐观锁写入和处理记录。所有修改工单的入口都走这里,
 * 调用方须在事务内:更新失败时整笔回滚,不留处理记录。
 */
@Component
public class ServiceOrderTransitions {
    @Autowired
    ServiceOrderMapper orderMapper;
    @Autowired
    ServiceRecordMapper recordMapper;

    /**
     * @param before 读出来的原工单
     * @param after  待写入的副本,状态已按流转表改好
     */
    public record Transition(ServiceAction action, ServiceActor actor, ServiceOrder before, ServiceOrder after) {
    }

    public ServiceOrder load(Long id, ServiceActor actor) {
        ServiceOrder order = id == null ? null : orderMapper.selectOne(new LambdaQueryWrapper<ServiceOrder>()
                .eq(ServiceOrder::getId, id)
                .eq(ServiceOrder::getEnterpriseId, actor.enterpriseId()));
        if (order == null) {
            throw ServiceDomainException.orderNotFound();
        }
        return order;
    }

    public Transition begin(ServiceAction action, OrderCommand command, ServiceActor actor, LogisticsKind kind) {
        ServiceOrder before = load(command.id(), actor);
        if (command.version() == null) {
            throw new ServiceDomainException("缺少版本号，请刷新后重试");
        }
        if (!command.version().equals(before.getVersion())) {
            throw ServiceDomainException.conflict();
        }
        ServiceOrderStatus result = ServiceOrderStateMachine.check(action, before, actor, kind);
        ServiceOrder after = new ServiceOrder();
        BeanUtils.copyProperties(before, after);
        after.setStatus(result);
        return new Transition(action, actor, before, after);
    }

    public void commit(Transition transition) {
        ServiceOrder before = transition.before();
        ServiceOrder after = transition.after();
        after.setUpdateTime(ServiceClock.now());
        after.setUpdateBy(transition.actor().name());
        boolean assigneeAction = ServiceOrderStateMachine.ruleOf(transition.action()).actor()
                != ServiceOrderStateMachine.ActorRule.MEMBER;
        int rows = orderMapper.updateGuarded(after, before.getVersion(), before.getStatus(),
                assigneeAction ? before.getAssigneeId() : null);
        if (rows == 0) {
            throw ServiceDomainException.conflict();
        }
        after.setVersion(before.getVersion() + 1);
    }

    public void addRecord(Transition transition, String content) {
        addRecord(transition.after(), transition.action(), transition.actor(), content, List.of(), r -> {
        });
    }

    public void addRecord(Transition transition, String content, Consumer<ServiceRecord> logistics) {
        addRecord(transition.after(), transition.action(), transition.actor(), content, List.of(), logistics);
    }

    /**
     * @param images    已经过 ServiceImageValidator 的图片
     * @param logistics 填轮次、节点、单号、日期、发生时间
     */
    public void addRecord(ServiceOrder order, ServiceAction action, ServiceActor actor, String content,
                          List<String> images, Consumer<ServiceRecord> logistics) {
        ServiceRecord record = new ServiceRecord();
        record.setEnterpriseId(actor.enterpriseId());
        record.setOrderId(order.getId());
        record.setAction(action);
        record.setContent(content);
        record.setImages(images.isEmpty() ? null : JSON.toJSONString(images));
        record.setImageCount(images.size());
        record.setOperatorId(actor.userId());
        record.setOperatorName(actor.name());
        record.setCreateTime(ServiceClock.now());
        record.setOccurTime(record.getCreateTime());
        logistics.accept(record);
        recordMapper.insert(record);
    }
}
