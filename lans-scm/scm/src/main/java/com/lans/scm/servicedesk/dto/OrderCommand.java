package com.lans.scm.servicedesk.dto;

/**
 * 修改类请求都带工单 id 和读取时的版本号
 */
public interface OrderCommand {
    Long id();

    Integer version();
}
