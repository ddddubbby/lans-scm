package com.lans.scm.servicedesk;

/**
 * 模块权限按角色绑定的菜单名判断
 */
public enum ServiceMenu {
    ORDER("ServiceOrder"),
    SETTING("ServiceSetting"),
    REPORT("ServiceReport");

    public final String menuName;

    ServiceMenu(String menuName) {
        this.menuName = menuName;
    }
}
