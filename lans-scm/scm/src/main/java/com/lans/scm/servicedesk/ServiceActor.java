package com.lans.scm.servicedesk;

/**
 * 当前操作人,只来自登录上下文
 *
 * @param admin 角色含 role_sys 或 role_qygly
 */
public record ServiceActor(int userId, String name, int enterpriseId, boolean admin) {
}
