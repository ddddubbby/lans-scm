package com.lans.scm.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.ServiceOrder;
import com.lans.scm.servicedesk.dto.*;

import java.util.List;

public interface ServiceOrderQueryService {
    Page<ServiceOrder> page(OrderPageQuery query);

    ViewCounts viewCounts();

    OrderDetail detail(long id);

    List<String> recordImages(long recordId);

    /**没有权限返回 0,不报错*/
    long todoCount();

    SerialInfo serialInfo(String serialCode);

    List<UserOption> assignees(String keyword);

    List<CustomerOption> customers(String keyword);

    List<ServiceOrder> history(String serialCode, Integer customerId, String customerName, Long excludeId);
}
