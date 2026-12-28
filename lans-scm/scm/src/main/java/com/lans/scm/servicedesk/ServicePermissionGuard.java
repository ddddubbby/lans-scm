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
import com.lans.scm.mapper.RoleMapper;
import com.lans.scm.mapper.UserMapper;
import com.lans.scm.util.LansTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 模块权限:每次请求都从库里读取用户在职状态和未删除角色,不信任登录时缓存的角色。
 * 当前用户的角色须绑定对应菜单。前端只按菜单角色控制显示,接口必须自己校验。
 */
@Component
public class ServicePermissionGuard {
    @Autowired
    MenuMapper menuMapper;
    @Autowired
    MenuRoleMapper menuRoleMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    RoleMapper roleMapper;

    /**
     * @param anyOf 绑定其中任意一个菜单即可
     */
    public ServiceActor require(ServiceMenu... anyOf) {
        return requireMenu(anyOf);
    }

    public ServiceActor requireMenu(ServiceMenu... anyOf) {
        return find(anyOf).orElseThrow(ServiceForbiddenException::new);
    }

    /**没有权限返回空,给不能报错的接口用*/
    public Optional<ServiceActor> find(ServiceMenu... anyOf) {
        User session = LansTools.getUser();
        if (session == null) {
            return Optional.empty();
        }
        Optional<User> live = liveUser(session.getId(), session.getEnterpriseId());
        if (live.isEmpty()) {
            return Optional.empty();
        }
        List<Role> roles = liveRoles(session.getId(), live.get().getEnterpriseId());
        if (!hasMenuBinding(roles, anyOf)) {
            return Optional.empty();
        }
        return Optional.of(actorOf(live.get(), roles));
    }

    /**当前登录用户是否拥有任意一个菜单权限*/
    public boolean hasMenu(ServiceMenu... anyOf) {
        User session = LansTools.getUser();
        if (session == null) {
            return false;
        }
        Optional<User> live = liveUser(session.getId(), session.getEnterpriseId());
        if (live.isEmpty()) {
            return false;
        }
        return hasMenuBinding(liveRoles(session.getId(), live.get().getEnterpriseId()), anyOf);
    }

    /**当前登录用户是否拥有管理角色,同样以库里的在职状态和未删除角色为准*/
    public boolean isAdmin() {
        User session = LansTools.getUser();
        if (session == null) {
            return false;
        }
        Optional<User> live = liveUser(session.getId(), session.getEnterpriseId());
        if (live.isEmpty()) {
            return false;
        }
        return isAdminRole(liveRoles(session.getId(), live.get().getEnterpriseId()));
    }

    /**供服务端校验其他员工(如工单接手人)是否真的拥有某个菜单权限*/
    public boolean userHasMenu(Integer userId, Integer enterpriseId, ServiceMenu menu) {
        if (userId == null || enterpriseId == null || menu == null) {
            return false;
        }
        Optional<User> live = liveUser(userId, enterpriseId);
        if (live.isEmpty()) {
            return false;
        }
        return hasMenuBinding(liveRoles(userId, enterpriseId), menu);
    }

    private Optional<User> liveUser(Integer userId, Integer enterpriseId) {
        if (userId == null || enterpriseId == null) {
            return Optional.empty();
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getId, userId)
                .eq(User::getEnterpriseId, enterpriseId)
                .eq(User::getDeleteStatus, 0));
        return user != null && user.isEnabled() ? Optional.of(user) : Optional.empty();
    }

    private List<Role> liveRoles(Integer userId, Integer enterpriseId) {
        if (userId == null || enterpriseId == null) {
            return List.of();
        }
        List<Role> roles = roleMapper.selectActiveRolesByUserId(userId, enterpriseId);
        return roles == null ? List.of() : roles;
    }

    private boolean hasMenuBinding(List<Role> roles, ServiceMenu... anyOf) {
        if (CollUtil.isEmpty(roles) || anyOf == null || anyOf.length == 0) {
            return false;
        }
        List<Integer> roleIds = roles.stream().map(Role::getId).filter(Objects::nonNull).distinct().toList();
        if (roleIds.isEmpty()) {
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
                .in(MenuRole::getRoleId, roleIds)) > 0;
    }

    private static boolean isAdminRole(List<Role> roles) {
        return roles.stream().map(Role::getTag)
                .anyMatch(tag -> RoleTags.SYS.equals(tag) || RoleTags.QYGLY.equals(tag));
    }

    private static ServiceActor actorOf(User user, List<Role> roles) {
        return new ServiceActor(user.getId(), user.getNickname(), user.getEnterpriseId(), isAdminRole(roles));
    }
}
