package com.lans.scm.servicedesk;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.Menu;
import com.lans.scm.bean.MenuRole;
import com.lans.scm.bean.Role;
import com.lans.scm.bean.User;
import com.lans.scm.common.RoleTags;
import com.lans.scm.mapper.MenuMapper;
import com.lans.scm.mapper.MenuRoleMapper;
import com.lans.scm.util.LansTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * 模块权限:当前用户的角色须绑定对应菜单。
 * 前端只按菜单角色控制显示,接口必须自己校验。
 */
@Component
public class ServicePermissionGuard {
    @Autowired
    MenuMapper menuMapper;
    @Autowired
    MenuRoleMapper menuRoleMapper;

    /**
     * @param anyOf 绑定其中任意一个菜单即可
     */
    public ServiceActor require(ServiceMenu... anyOf) {
        return find(anyOf).orElseThrow(ServiceForbiddenException::new);
    }

    /**没有权限返回空,给不能报错的接口用*/
    public Optional<ServiceActor> find(ServiceMenu... anyOf) {
        User user = LansTools.getUser();
        return user != null && hasAny(user, anyOf) ? Optional.of(actorOf(user)) : Optional.empty();
    }

    private boolean hasAny(User user, ServiceMenu... anyOf) {
        List<Role> roles = user.getRoles();
        if (CollUtil.isEmpty(roles)) {
            return false;
        }
        List<Long> menuIds = menuMapper.selectList(new LambdaQueryWrapper<Menu>()
                        .in(Menu::getName, Arrays.stream(anyOf).map(m -> m.menuName).toList())
                        .eq(Menu::getDeleteStatus, 0))
                .stream().map(Menu::getId).toList();
        if (menuIds.isEmpty()) {
            return false;
        }
        return menuRoleMapper.selectCount(new LambdaQueryWrapper<MenuRole>()
                .in(MenuRole::getMenuId, menuIds)
                .in(MenuRole::getRoleId, roles.stream().map(Role::getId).toList())) > 0;
    }

    private static ServiceActor actorOf(User user) {
        boolean admin = user.getRoles().stream()
                .anyMatch(r -> RoleTags.SYS.equals(r.getTag()) || RoleTags.QYGLY.equals(r.getTag()));
        return new ServiceActor(user.getId(), user.getNickname(), user.getEnterpriseId(), admin);
    }
}
