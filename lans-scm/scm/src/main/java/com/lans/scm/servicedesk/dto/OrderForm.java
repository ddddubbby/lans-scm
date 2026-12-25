package com.lans.scm.servicedesk.dto;

import com.lans.scm.servicedesk.ServiceType;

import java.util.List;

/**
 * 创建和修改基本信息。创建不传 id、version;修改不处理 images
 */
public record OrderForm(Long id, Integer version, Integer customerId, String customerName, String linkman,
                        String linkphone, String serialCode, String goodsName, ServiceType serviceType,
                        String problem, List<String> images, AssignRequest assign) implements OrderCommand {
}
