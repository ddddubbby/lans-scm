package com.lans.scm.servicedesk;

import com.lans.scm.bean.Menu;
import com.lans.scm.bean.Role;
import com.lans.scm.bean.User;
import com.lans.scm.mapper.MenuMapper;
import com.lans.scm.mapper.MenuRoleMapper;
import com.lans.scm.mapper.RoleMapper;
import com.lans.scm.mapper.UserMapper;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ServiceDeskPermissionGuardTest {
    private MenuMapper menuMapper;
    private MenuRoleMapper menuRoleMapper;
    private UserMapper userMapper;
    private RoleMapper roleMapper;
    private ServicePermissionGuard guard;

    private static Role role(int id, String tag) {
        Role role = new Role();
        role.setId(id);
        role.setTag(tag);
        role.setDeleteStatus(0);
        return role;
    }

    private static User user(int id, int enterpriseId, String nickname, boolean enabled) {
        User user = new User();
        user.setId(id);
        user.setEnterpriseId(enterpriseId);
        user.setNickname(nickname);
        user.setUsername("u" + id);
        user.setDeleteStatus(0);
        ReflectionTestUtils.setField(user, "enabled", enabled);
        return user;
    }

    private void login(User session, Role... cachedRoles) {
        session.setRoles(List.of(cachedRoles));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(session, null, List.of()));
    }

    @BeforeAll
    static void initTableInfo() {
        ServiceDeskTestSupport.initTableInfo();
    }

    @BeforeEach
    void setUp() {
        menuMapper = mock(MenuMapper.class);
        menuRoleMapper = mock(MenuRoleMapper.class);
        userMapper = mock(UserMapper.class);
        roleMapper = mock(RoleMapper.class);
        guard = new ServicePermissionGuard();
        ReflectionTestUtils.setField(guard, "menuMapper", menuMapper);
        ReflectionTestUtils.setField(guard, "menuRoleMapper", menuRoleMapper);
        ReflectionTestUtils.setField(guard, "userMapper", userMapper);
        ReflectionTestUtils.setField(guard, "roleMapper", roleMapper);

        Menu order = new Menu();
        order.setId(501L);
        order.setName(ServiceMenu.ORDER.menuName);
        order.setDeleteStatus(0);
        lenient().when(menuMapper.selectList(any())).thenReturn(List.of(order));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void cachedAdminRoleIsIgnoredAfterLiveRoleRevoked() {
        login(user(1001, 9001, "王主管", true), role(1, "role_sys"));
        when(userMapper.selectOne(any())).thenReturn(user(1001, 9001, "王主管", true));
        when(roleMapper.selectActiveRolesByUserId(1001, 9001)).thenReturn(List.of());

        assertFalse(guard.hasMenu(ServiceMenu.ORDER));
        assertFalse(guard.isAdmin());
        assertTrue(guard.find(ServiceMenu.ORDER).isEmpty());
        ServiceForbiddenException ex = assertThrows(ServiceForbiddenException.class,
                () -> guard.require(ServiceMenu.ORDER));
        assertEquals("无权限访问该功能", ex.getMessage());
        assertThrows(ServiceForbiddenException.class, () -> guard.requireMenu(ServiceMenu.ORDER));
        assertFalse(guard.userHasMenu(1001, 9001, ServiceMenu.ORDER));
    }

    @Test
    void disabledOrDeletedUserLosesEverythingEvenWithLiveAdminRole() {
        login(user(1001, 9001, "王主管", true), role(1, "role_sys"));
        when(roleMapper.selectActiveRolesByUserId(1001, 9001)).thenReturn(List.of(role(1, "role_sys")));
        when(menuRoleMapper.selectCount(any())).thenReturn(1L);

        // 库里已删/不在本企业
        when(userMapper.selectOne(any())).thenReturn(null);
        assertFalse(guard.hasMenu(ServiceMenu.ORDER));
        assertFalse(guard.isAdmin());
        assertThrows(ServiceForbiddenException.class, () -> guard.require(ServiceMenu.ORDER));
        assertFalse(guard.userHasMenu(1001, 9001, ServiceMenu.ORDER));

        // 库里还在但已停用
        when(userMapper.selectOne(any())).thenReturn(user(1001, 9001, "王主管", false));
        assertFalse(guard.hasMenu(ServiceMenu.ORDER));
        assertFalse(guard.isAdmin());
        assertThrows(ServiceForbiddenException.class, () -> guard.require(ServiceMenu.ORDER));
        assertFalse(guard.userHasMenu(1001, 9001, ServiceMenu.ORDER));
    }

    @Test
    void activeUserWithLiveRoleGetsMenuAndAdminFromLiveRecord() {
        login(user(1001, 9001, "旧缓存昵称", true), role(1, "role_sys"));
        when(userMapper.selectOne(any())).thenReturn(user(1001, 9001, "库中姓名", true));
        when(roleMapper.selectActiveRolesByUserId(1001, 9001)).thenReturn(List.of(role(2, "role_qygly")));
        when(menuRoleMapper.selectCount(any())).thenReturn(1L);

        assertTrue(guard.hasMenu(ServiceMenu.ORDER));
        assertTrue(guard.isAdmin());
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        assertEquals(1001, actor.userId());
        assertEquals("库中姓名", actor.name());
        assertEquals(9001, actor.enterpriseId());
        assertTrue(actor.admin());
        assertTrue(guard.find(ServiceMenu.ORDER).isPresent());
    }

    @Test
    void userHasMenuRequiresActiveUserAndLiveMenuBinding() {
        when(userMapper.selectOne(any())).thenReturn(user(1005, 9001, "周婷", true));
        when(roleMapper.selectActiveRolesByUserId(1005, 9001)).thenReturn(List.of(role(4, "role_plain")));
        when(menuRoleMapper.selectCount(any())).thenReturn(0L);
        assertFalse(guard.userHasMenu(1005, 9001, ServiceMenu.ORDER));

        when(menuRoleMapper.selectCount(any())).thenReturn(1L);
        assertTrue(guard.userHasMenu(1005, 9001, ServiceMenu.ORDER));

        when(userMapper.selectOne(any())).thenReturn(null);
        assertFalse(guard.userHasMenu(1005, 9001, ServiceMenu.ORDER));
        assertFalse(guard.userHasMenu(null, 9001, ServiceMenu.ORDER));
        assertFalse(guard.userHasMenu(1005, null, ServiceMenu.ORDER));
        assertFalse(guard.userHasMenu(1005, 9001, null));
    }

    @Test
    void roleBoundToAnotherEnterpriseNeverGrantsMenuOrAdminHere() {
        login(user(1001, 9001, "王主管", true), role(1, "role_sys"));
        when(userMapper.selectOne(any())).thenReturn(user(1001, 9001, "王主管", true));
        // 9002 企业的 user_role 关联不会被 9001 的查询命中
        when(roleMapper.selectActiveRolesByUserId(1001, 9001)).thenReturn(List.of());
        when(roleMapper.selectActiveRolesByUserId(1001, 9002)).thenReturn(List.of(role(2, "role_qygly")));

        assertFalse(guard.hasMenu(ServiceMenu.ORDER));
        assertFalse(guard.isAdmin());
        assertFalse(guard.userHasMenu(1001, 9001, ServiceMenu.ORDER));
        assertTrue(guard.find(ServiceMenu.ORDER).isEmpty());
        verify(roleMapper, atLeastOnce()).selectActiveRolesByUserId(1001, 9001);
        verify(roleMapper, never()).selectActiveRolesByUserId(1001, 9002);
    }

    @Test
    void liveRoleAndAssigneeSqlScopeUserRoleEnterprise() throws Exception {
        String roleSql = String.join(" ", RoleMapper.class
                .getMethod("selectActiveRolesByUserId", Integer.class, Integer.class)
                .getAnnotation(Select.class).value());
        assertTrue(roleSql.contains("(ur.enterpriseId = #{enterpriseId} OR ur.enterpriseId IS NULL)"), roleSql);

        String assigneeSql = String.join(" ", UserMapper.class
                .getMethod("selectAssignableUsers", int.class, String.class, String.class, int.class)
                .getAnnotation(Select.class).value());
        assertTrue(assigneeSql.contains("(ur.enterpriseId = #{enterpriseId} OR ur.enterpriseId IS NULL)"),
                assigneeSql);
    }

    @Test
    void noAuthenticatedUserHasNothing() {
        assertFalse(guard.hasMenu(ServiceMenu.ORDER));
        assertFalse(guard.isAdmin());
        assertTrue(guard.find(ServiceMenu.ORDER).isEmpty());
        assertThrows(ServiceForbiddenException.class, () -> guard.require(ServiceMenu.ORDER));
        verifyNoInteractions(userMapper, roleMapper);
    }
}
