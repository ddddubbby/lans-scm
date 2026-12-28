package com.lans.scm.servicedesk.dto;

import com.lans.scm.bean.ServiceOrder;
import com.lans.scm.bean.ServiceRecord;
import lombok.Data;

import java.util.List;

@Data
public class OrderDetail {
    private ServiceOrder order;
    private List<ServiceRecord> records;
    private List<DocLinkView> docs;
    /**同一机器号的其他工单数*/
    private long serialCount;
    /**同一客户的其他工单数*/
    private long customerCount;
    private Boolean canOperate;
    private Boolean canAssign;
    private Boolean isAdmin;
}
