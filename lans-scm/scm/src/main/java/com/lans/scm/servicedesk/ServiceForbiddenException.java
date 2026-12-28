package com.lans.scm.servicedesk;

public class ServiceForbiddenException extends RuntimeException {
    public ServiceForbiddenException() {
        super("无权限访问该功能");
    }
}
