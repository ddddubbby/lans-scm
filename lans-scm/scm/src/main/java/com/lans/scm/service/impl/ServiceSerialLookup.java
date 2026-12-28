package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.TaskSerialProduct;
import com.lans.scm.mapper.TaskSerialProductMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 生产入库的序列号格式不保证,原值和统一后的值都查,恰好一条才算匹配
 */
@Component
public class ServiceSerialLookup {
    @Autowired
    TaskSerialProductMapper serialProductMapper;

    public TaskSerialProduct findUnique(String raw, String normalized, int enterpriseId) {
        List<TaskSerialProduct> matches = serialProductMapper.selectList(new LambdaQueryWrapper<TaskSerialProduct>()
                .select(TaskSerialProduct::getId, TaskSerialProduct::getGoodsName)
                .eq(TaskSerialProduct::getEnterpriseId, enterpriseId)
                .in(TaskSerialProduct::getSerialCode, List.of(raw.strip(), normalized)));
        return matches.size() == 1 ? matches.get(0) : null;
    }
}
