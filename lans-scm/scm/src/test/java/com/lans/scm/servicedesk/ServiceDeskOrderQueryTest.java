package com.lans.scm.servicedesk;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.ServiceOrder;
import com.lans.scm.bean.User;
import com.lans.scm.mapper.*;
import com.lans.scm.service.ServiceOrderDocService;
import com.lans.scm.service.impl.ServiceOrderQueryServiceImpl;
import com.lans.scm.service.impl.ServiceOrderTransitions;
import com.lans.scm.service.impl.ServiceSerialLookup;
import com.lans.scm.servicedesk.dto.OrderPageQuery;
import com.lans.scm.servicedesk.dto.UserOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ServiceDeskOrderQueryTest {
    private static final ServiceActor ACTOR = new ServiceActor(1001, "王主管", 9001, true);
    private static final ServiceActor OTHER_USER = new ServiceActor(1002, "陈芳", 9001, false);

    private ServicePermissionGuard guard;
    private ServiceOrderMapper orderMapper;
    private UserMapper userMapper;
    private ServiceOrderQueryServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        ServiceDeskTestSupport.initTableInfo();
    }

    @BeforeEach
    void setUp() {
        guard = mock(ServicePermissionGuard.class);
        orderMapper = mock(ServiceOrderMapper.class);
        userMapper = mock(UserMapper.class);

        service = new ServiceOrderQueryServiceImpl();
        ReflectionTestUtils.setField(service, "guard", guard);
        ReflectionTestUtils.setField(service, "transitions", mock(ServiceOrderTransitions.class));
        ReflectionTestUtils.setField(service, "serialLookup", mock(ServiceSerialLookup.class));
        ReflectionTestUtils.setField(service, "docService", mock(ServiceOrderDocService.class));
        ReflectionTestUtils.setField(service, "orderMapper", orderMapper);
        ReflectionTestUtils.setField(service, "recordMapper", mock(ServiceRecordMapper.class));
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "customerMapper", mock(CustomerMapper.class));

        when(guard.require(ServiceMenu.ORDER)).thenReturn(ACTOR);
        doAnswer(inv -> inv.getArgument(0)).when(orderMapper).selectPage(any(Page.class), any(QueryWrapper.class));
    }

    private QueryWrapper<ServiceOrder> pageWrapper(OrderPageQuery query) {
        service.page(query);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<QueryWrapper<ServiceOrder>> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(orderMapper).selectPage(any(Page.class), captor.capture());
        return captor.getValue();
    }

    @Test
    void idsFilterMatchesExactOrdersWithoutCreateTimeConstraint() {
        OrderPageQuery query = new OrderPageQuery();
        query.setIds(" 1 , 5 , 9 , 5 ");
        QueryWrapper<ServiceOrder> wrapper = pageWrapper(query);

        String sql = wrapper.getSqlSegment();
        Collection<Object> values = wrapper.getParamNameValuePairs().values();
        assertTrue(sql.contains("id IN"), sql);
        assertTrue(values.contains(1L) && values.contains(5L) && values.contains(9L), values.toString());
        assertEquals(3, values.stream().filter(v -> v instanceof Long).count(), values.toString());
        assertFalse(sql.contains("createTime"), "ids 下钻不应带创建时间条件: " + sql);
    }

    @Test
    void invalidIdsAreRejectedWithUnifiedParameterMessage() {
        List<String> malformed = List.of("abc", "1,x,3", "0", "-1", "1,,2", "1,", ",1", "1.5",
                "1;DROP TABLE service_order", "99999999999999999999999999",
                IntStream.rangeClosed(1, 201).mapToObj(String::valueOf).collect(Collectors.joining(",")));
        for (String bad : malformed) {
            OrderPageQuery query = new OrderPageQuery();
            query.setIds(bad);
            ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.page(query), bad);
            assertEquals("请求参数格式不正确", ex.getMessage(), bad);
        }
        verify(orderMapper, never()).selectPage(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void blankIdsIsIgnored() {
        OrderPageQuery query = new OrderPageQuery();
        query.setIds("   ");
        QueryWrapper<ServiceOrder> wrapper = pageWrapper(query);
        assertFalse(wrapper.getSqlSegment().contains("id IN"), wrapper.getSqlSegment());
    }

    @Test
    void customerKeywordAlsoMatchesLinkmanAndLinkphone() {
        OrderPageQuery query = new OrderPageQuery();
        query.setCustomer(" 13957100001 ");
        QueryWrapper<ServiceOrder> wrapper = pageWrapper(query);

        String sql = wrapper.getSqlSegment();
        Collection<Object> values = wrapper.getParamNameValuePairs().values();
        assertTrue(sql.contains("customerName LIKE") && sql.contains("linkman LIKE")
                && sql.contains("linkphone LIKE"), sql);
        assertEquals(3, values.stream().filter("%13957100001%"::equals).count(), values.toString());
    }

    @Test
    void assigneesDelegatesToLiveMenuPermissionFilteredQuery() {
        User admin = new User();
        admin.setId(1001);
        admin.setNickname("王主管");
        admin.setUsername("admin");
        when(userMapper.selectAssignableUsers(9001, "ServiceOrder", "chen", 50)).thenReturn(List.of(admin));

        List<UserOption> options = service.assignees("  chen ");

        assertEquals(List.of(new UserOption(1001, "王主管", "admin")), options);
        verify(userMapper).selectAssignableUsers(9001, "ServiceOrder", "chen", 50);
    }

    @Test
    void assigneesBlankKeywordPassesNullAndStillFiltersByMenu() {
        when(userMapper.selectAssignableUsers(9001, "ServiceOrder", null, 50)).thenReturn(List.of());

        assertTrue(service.assignees("  ").isEmpty());
        verify(userMapper).selectAssignableUsers(9001, "ServiceOrder", null, 50);
    }

    @Test
    void todoCountReturnsZeroWhenGuardHasNoLiveMenuPermission() {
        when(guard.find(ServiceMenu.ORDER)).thenReturn(Optional.empty());
        assertEquals(0L, service.todoCount());
        verify(orderMapper, never()).selectCount(any());
    }

    @Test
    void todoCountUsesLiveActorWhenPermitted() {
        when(guard.find(ServiceMenu.ORDER)).thenReturn(Optional.of(OTHER_USER));
        when(orderMapper.selectCount(any())).thenReturn(3L);
        assertEquals(3L, service.todoCount());
    }
}
