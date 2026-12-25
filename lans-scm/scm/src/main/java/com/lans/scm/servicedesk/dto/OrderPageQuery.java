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
    /**按逗号分隔的工单 id 精确过滤(旧下钻参数),最多 200 个*/
    private String ids;
    /**报表下钻月份 YYYY-MM,与 reportMetric 成对出现,服务端现算对应工单再分页*/
    private String reportMonth;
    /**报表下钻指标:total/unclosed/quality/training/calibration/repair/parts/repairTime*/
    private String reportMetric;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;
    private ServiceOrderSort sort;
    private Integer currentPage;
    private Integer pageSize;
}
