package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.ServiceOrderScope;
import com.lans.scm.servicedesk.ServiceOrderSort;
import com.lans.scm.servicedesk.ServiceOrderStatus;
import com.lans.scm.servicedesk.ServiceType;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class OrderPageQuery {
    private ServiceOrderScope scope;
    private ServiceOrderStatus status;
    private ServiceType serviceType;
    /**客户名称模糊查询*/
    private String customer;
    private Integer customerId;
    private String serialCode;
    private String code;
    /**按逗号分隔的工单 id 精确过滤(报表下钻),最多 200 个*/
    private String ids;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;
    private ServiceOrderSort sort;
    private Integer currentPage;
    private Integer pageSize;
}
