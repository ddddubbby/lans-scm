package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.ServiceDict;
import com.lans.scm.mapper.ServiceDictMapper;
import com.lans.scm.service.ServiceDictService;
import com.lans.scm.servicedesk.*;
import com.lans.scm.servicedesk.dto.DictForm;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class ServiceDictServiceImpl implements ServiceDictService {
    private static final int NAME_MAX = 20;

    @Autowired
    ServicePermissionGuard guard;
    @Autowired
    ServiceDictMapper dictMapper;
    @Autowired
    PlatformTransactionManager transactionManager;

    @Override
    public List<ServiceDict> list(ServiceDictType type) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER, ServiceMenu.SETTING, ServiceMenu.REPORT);
        ensureSeeded(actor.enterpriseId());
        return dictMapper.selectList(enterpriseDict(actor.enterpriseId())
                .eq(type != null, ServiceDict::getType, type)
                .orderByAsc(ServiceDict::getParentId, ServiceDict::getSort, ServiceDict::getId));
    }

    /**
     * 首次访问时初始化默认字典。用企业行的排他锁按企业串行化:
     * 并发请求排队等赢家提交后再查一次数量, 不会撞唯一键回滚后读到空表, 也不会跨企业互相阻塞。
     */
    private void ensureSeeded(int enterpriseId) {
        if (dictMapper.selectCount(enterpriseDict(enterpriseId)) > 0) {
            return;
        }
        TransactionTemplate seeding = new TransactionTemplate(transactionManager);
        seeding.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        try {
            seeding.executeWithoutResult(status -> {
                dictMapper.lockEnterprise(enterpriseId);
                if (dictMapper.selectCount(enterpriseDict(enterpriseId)) > 0) {
                    return;
                }
                insertDefaults(enterpriseId);
            });
        } catch (DuplicateKeyException | PessimisticLockingFailureException e) {
            // 兜底:企业行不存在等极端情况下仍有唯一键挡住重复写入
            log.info("企业 {} 的默认服务字典已由其他请求写入", enterpriseId);
        }
    }

    private void insertDefaults(int enterpriseId) {
        ServiceDictType measure = ServiceDictType.MEASURE;
        insert(enterpriseId, measure, 0, "线上服务", false, false, 1);
        insert(enterpriseId, measure, 0, "配件邮寄", true, false, 2);
        insert(enterpriseId, measure, 0, "整机返修", false, true, 3);
        insert(enterpriseId, measure, 0, "退货", false, false, 4);
        insert(enterpriseId, measure, 0, "换货", false, false, 5);
        insert(enterpriseId, measure, 0, "客诉回访", false, false, 6);
        ServiceDictType tag = ServiceDictType.TAG;
        insert(enterpriseId, tag, 0, "计量问题", false, false, 1);
        insert(enterpriseId, tag, 0, "软件问题", false, false, 2);
        long hardware = insert(enterpriseId, tag, 0, "硬件问题", false, false, 3);
        insert(enterpriseId, tag, hardware, "结构问题", false, false, 1);
        insert(enterpriseId, tag, hardware, "电源问题", false, false, 2);
    }

    private long insert(int enterpriseId, ServiceDictType type, long parentId, String name,
                        boolean needShip, boolean needReturn, int sort) {
        ServiceDict dict = new ServiceDict();
        dict.setEnterpriseId(enterpriseId);
        dict.setType(type);
        dict.setParentId(parentId);
        dict.setName(name);
        dict.setNeedShip(needShip);
        dict.setNeedReturn(needReturn);
        dict.setEnabled(true);
        dict.setSort(sort);
        LocalDateTime now = ServiceClock.now();
        dict.setCreateTime(now);
        dict.setUpdateTime(now);
        dictMapper.insert(dict);
        return dict.getId();
    }

    @Override
    @Transactional
    public ServiceDict save(DictForm form) {
        ServiceActor actor = guard.require(ServiceMenu.SETTING);
        String name = ServiceText.required(form.name(), "名称", NAME_MAX);
        // 锁住本企业字典,避免两个并发移动把标签连成环
        List<ServiceDict> all = dictMapper.selectList(enterpriseDict(actor.enterpriseId()).last("FOR UPDATE"));

        ServiceDict dict;
        if (form.id() == null) {
            if (form.type() == null) {
                throw new ServiceDomainException("请指定字典类型");
            }
            dict = new ServiceDict();
            dict.setEnterpriseId(actor.enterpriseId());
            dict.setType(form.type());
            dict.setEnabled(true);
            dict.setCreateTime(ServiceClock.now());
        } else {
            dict = all.stream().filter(d -> d.getId().equals(form.id())).findFirst()
                    .orElseThrow(() -> new ServiceDomainException("字典项不存在"));
            if (form.type() != null && form.type() != dict.getType()) {
                throw new ServiceDomainException("字典类型不能修改");
            }
        }
        dict.setName(name);
        long parentId = form.parentId() != null ? form.parentId() : dict.getParentId();
        if (dict.getType() == ServiceDictType.MEASURE) {
            if (parentId != 0) {
                throw new ServiceDomainException("处理对策不分级");
            }
            if (form.needShip() != null) {
                dict.setNeedShip(form.needShip());
            }
            if (form.needReturn() != null) {
                dict.setNeedReturn(form.needReturn());
            }
        } else {
            new ServiceTagTree(all).checkParent(dict.getId(), parentId);
        }
        dict.setParentId(parentId);
        if (form.enabled() != null) {
            dict.setEnabled(form.enabled());
        }
        if (form.sort() != null) {
            dict.setSort(form.sort());
        }
        boolean duplicate = all.stream().anyMatch(d -> !d.getId().equals(dict.getId())
                && d.getType() == dict.getType() && d.getParentId() == dict.getParentId()
                && d.getName().equalsIgnoreCase(name));
        if (duplicate) {
            throw duplicateName(name);
        }
        dict.setUpdateTime(ServiceClock.now());
        try {
            if (dict.getId() == null) {
                dictMapper.insert(dict);
            } else {
                dictMapper.update(dict, enterpriseDict(actor.enterpriseId()).eq(ServiceDict::getId, dict.getId()));
            }
        } catch (DuplicateKeyException e) {
            throw duplicateName(name);
        }
        return dict;
    }

    private static ServiceDomainException duplicateName(String name) {
        return new ServiceDomainException("同级已经有「" + name + "」");
    }

    private static LambdaQueryWrapper<ServiceDict> enterpriseDict(int enterpriseId) {
        return new LambdaQueryWrapper<ServiceDict>().eq(ServiceDict::getEnterpriseId, enterpriseId);
    }
}
