package com.lans.scm.servicedesk;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.lans.scm.bean.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;

import java.util.List;

/**
 * 纯单元测试没有启动 MyBatis,手工注册 Lambda 字段缓存,让 LambdaQueryWrapper 能生成列名。
 */
final class ServiceDeskTestSupport {
    private static boolean initialized;

    private ServiceDeskTestSupport() {
    }

    static synchronized void initTableInfo() {
        if (initialized) {
            return;
        }
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        List<Class<?>> entities = List.of(ServiceOrder.class, ServiceRecord.class, ServiceOrderDoc.class,
                ServiceDict.class, Customer.class, User.class, Role.class, Menu.class, MenuRole.class,
                OrderItemSaleOut.class, TaskSerialProduct.class);
        for (Class<?> entity : entities) {
            TableInfoHelper.initTableInfo(assistant, entity);
        }
        initialized = true;
    }
}
