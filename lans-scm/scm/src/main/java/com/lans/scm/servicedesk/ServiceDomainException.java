package com.lans.scm.servicedesk;

/**
 * 业务规则、校验、并发冲突和查不到数据,提示语直接给用户看
 */
public class ServiceDomainException extends RuntimeException {
    public ServiceDomainException(String message) {
        super(message);
    }

    public static ServiceDomainException conflict() {
        return new ServiceDomainException("工单已被他人更新，请刷新后重试");
    }

    public static ServiceDomainException orderNotFound() {
        return new ServiceDomainException("工单不存在");
    }
}
