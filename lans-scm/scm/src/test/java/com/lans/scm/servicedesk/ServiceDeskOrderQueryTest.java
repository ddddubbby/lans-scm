package com.lans.scm.servicedesk;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.ServiceOrder;
import com.lans.scm.bean.User;
import com.lans.scm.mapper.*;
import com.lans.scm.service.ServiceOrderDocService;
import com.lans.scm.service.ServiceReportService;
import com.lans.scm.service.impl.ServiceOrderQueryServiceImpl;
import com.lans.scm.service.impl.ServiceOrderTransitions;
import com.lans.scm.service.impl.ServiceSerialLookup;
import com.lans.scm.servicedesk.dto.MonthlyReport;
import com.lans.scm.servicedesk.dto.OrderPageQuery;
import com.lans.scm.servicedesk.dto.SerialInfo;
import com.lans.scm.servicedesk.dto.UserOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Map;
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
    private ServiceReportService reportService;
    private ServiceSerialLookup serialLookup;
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
        reportService = mock(ServiceReportService.class);
        serialLookup = mock(ServiceSerialLookup.class);

        service = new ServiceOrderQueryServiceImpl();
        ReflectionTestUtils.setField(service, "guard", guard);
        ReflectionTestUtils.setField(service, "transitions", mock(ServiceOrderTransitions.class));
        ReflectionTestUtils.setField(service, "serialLookup", serialLookup);
        ReflectionTestUtils.setField(service, "docService", mock(ServiceOrderDocService.class));
        ReflectionTestUtils.setField(service, "orderMapper", orderMapper);
        ReflectionTestUtils.setField(service, "recordMapper", mock(ServiceRecordMapper.class));
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "customerMapper", mock(CustomerMapper.class));
        ReflectionTestUtils.setField(service, "reportService", reportService);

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
    void reportDrillPaginatesOverTwoHundredIdsWithoutCreateTimeCap() {
        List<Long> ids = IntStream.rangeClosed(1, 201).mapToObj(Long::valueOf).toList();
        MonthlyReport report = new MonthlyReport();
        report.setDrillOrderIds(Map.of("total", ids));
        when(reportService.computeMonthly(9001, YearMonth.of(2026, 12))).thenReturn(report);

        OrderPageQuery query = new OrderPageQuery();
        query.setReportMonth("2026-12");
        query.setReportMetric("total");
        query.setCurrentPage(11);
        query.setPageSize(20);
        service.page(query);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Page<ServiceOrder>> pageCaptor = ArgumentCaptor.forClass(Page.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<QueryWrapper<ServiceOrder>> wrapperCaptor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(orderMapper).selectPage(pageCaptor.capture(), wrapperCaptor.capture());
        assertEquals(11, pageCaptor.getValue().getCurrent());
        assertEquals(20, pageCaptor.getValue().getSize());
        String sql = wrapperCaptor.getValue().getSqlSegment();
        assertTrue(sql.contains("id IN"), sql);
        assertFalse(sql.contains("createTime"), "服务端下钻不应带创建时间条件: " + sql);
        Collection<Object> values = wrapperCaptor.getValue().getParamNameValuePairs().values();
        assertTrue(values.containsAll(ids), "201 个下钻工单编号应全部参与过滤");
        verify(reportService).computeMonthly(9001, YearMonth.of(2026, 12));
    }

    @Test
    void reportDrillWithNoMatchingOrdersReturnsEmptyPageWithoutQuerying() {
        MonthlyReport report = new MonthlyReport();
        report.setDrillOrderIds(Map.of("parts", List.of()));
        when(reportService.computeMonthly(9001, YearMonth.of(2026, 12))).thenReturn(report);

        OrderPageQuery query = new OrderPageQuery();
        query.setReportMonth("2026-12");
        query.setReportMetric("parts");
        Page<ServiceOrder> page = service.page(query);

        assertEquals(0, page.getTotal());
        assertTrue(page.getRecords().isEmpty());
        verify(orderMapper, never()).selectPage(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void reportDrillRejectsMissingOrInvalidMonthAndMetric() {
        List<String[]> malformed = List.of(
                new String[]{"2026-12", null},
                new String[]{null, "total"},
                new String[]{"2026-13", "total"},
                new String[]{"2026-1", "total"},
                new String[]{"2026-12", "unknown"});
        for (String[] pair : malformed) {
            OrderPageQuery query = new OrderPageQuery();
            query.setReportMonth(pair[0]);
            query.setReportMetric(pair[1]);
            ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.page(query));
            assertEquals("请求参数格式不正确", ex.getMessage(), String.join("/", pair[0], pair[1]));
        }
        verifyNoInteractions(reportService);
        verify(orderMapper, never()).selectPage(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void customerKeywordAlsoMatchesLinkmanAndLinkphone() {
        OrderPageQuery query = new OrderPageQuery();
        query.setCustomer(" 13957100001 ");
        QueryWrapper<ServiceOrder> wrapper = pageWrapper(query);

        String sql = wrapper.getSqlSegment();
        Collection<Object> values = wrapper.getParamNameValuePairs().values();
        assertTrue(sql.contains("customerName LIKE") && sql.contains("linkman LIKE")
                && sql.contains("linkphone LIKE") && sql.contains("serialCode LIKE"), sql);
        assertEquals(4, values.stream().filter("%13957100001%"::equals).count(), values.toString());
    }

    @Test
    void customerKeywordAlsoMatchesNormalizedSerialForFullAndPartialInput() {
        for (String[] c : new String[][]{
                {"SN240655", "SN240655"}, {"sn 240655", "SN240655"}, {"240655", "240655"}}) {
            clearInvocations(orderMapper);
            OrderPageQuery query = new OrderPageQuery();
            query.setCustomer(" " + c[0] + " ");
            QueryWrapper<ServiceOrder> wrapper = pageWrapper(query);

            String sql = wrapper.getSqlSegment();
            Collection<Object> values = wrapper.getParamNameValuePairs().values();
            assertTrue(sql.contains("serialCode LIKE"), c[0] + " -> " + sql);
            assertTrue(values.contains("%" + c[1] + "%"), c[0] + " -> " + values);
            assertTrue(values.contains("%" + c[0] + "%"), c[0] + " -> " + values);
        }
    }

    @Test
    void serialCodeFilterMatchesPartialNormalizedValue() {
        for (String[] c : new String[][]{
                {"SN240655", "SN240655"}, {"sn 240655", "SN240655"}, {"240655", "240655"}}) {
            clearInvocations(orderMapper);
            OrderPageQuery query = new OrderPageQuery();
            query.setSerialCode(c[0]);
            QueryWrapper<ServiceOrder> wrapper = pageWrapper(query);

            String sql = wrapper.getSqlSegment();
            Collection<Object> values = wrapper.getParamNameValuePairs().values();
            assertTrue(sql.contains("serialCode LIKE"), c[0] + " -> " + sql);
            assertFalse(sql.contains("serialCode ="), c[0] + " -> " + sql);
            assertTrue(values.contains("%" + c[1] + "%"), c[0] + " -> " + values);
        }
    }

    @Test
    void serialInfoStaysExactAndReturnsOpenOrderCustomerAndOwner() {
        ServiceOrder open = new ServiceOrder();
        open.setId(11L);
        open.setStatus(ServiceOrderStatus.SUMMARIZING);
        open.setAssigneeId(1002);
        open.setAssigneeName("陈芳");
        open.setCustomerId(5001);
        open.setCustomerName("杭州精衡仪器有限公司");
        open.setProblem("开机不显示");
        ServiceOrder closed = new ServiceOrder();
        closed.setId(12L);
        closed.setStatus(ServiceOrderStatus.CLOSED);
        when(serialLookup.findUnique(" sn 240655 ", "SN240655", 9001)).thenReturn(null);
        when(orderMapper.selectList(any())).thenReturn(List.of(open, closed));

        SerialInfo info = service.serialInfo(" sn 240655 ");

        assertEquals("SN240655", info.serialCode());
        assertEquals(2, info.serviceCount());
        assertEquals(1, info.openOrders().size());
        SerialInfo.OpenOrder row = info.openOrders().get(0);
        assertEquals(11L, row.id());
        assertEquals("FW00000011", row.code());
        assertEquals(ServiceOrderStatus.SUMMARIZING, row.status());
        assertEquals(1002, row.assigneeId());
        assertEquals("陈芳", row.assigneeName());
        assertEquals(5001, row.customerId());
        assertEquals("杭州精衡仪器有限公司", row.customerName());
        assertEquals("开机不显示", row.problem());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<ServiceOrder>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(orderMapper).selectList(captor.capture());
        String sql = captor.getValue().getSqlSegment();
        assertTrue(sql.contains("serialCode ="), sql);
        assertFalse(sql.contains("serialCode LIKE"), sql);
        assertTrue(captor.getValue().getParamNameValuePairs().values().contains("SN240655"));
        verify(serialLookup).findUnique(" sn 240655 ", "SN240655", 9001);
    }

    @Test
    void historyStaysExactOnSerialCode() {
        when(orderMapper.selectList(any())).thenReturn(List.of());

        service.history(" sn 240655 ", null, null, null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<ServiceOrder>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(orderMapper).selectList(captor.capture());
        String sql = captor.getValue().getSqlSegment();
        assertTrue(sql.contains("serialCode ="), sql);
        assertFalse(sql.contains("serialCode LIKE"), sql);
        assertTrue(captor.getValue().getParamNameValuePairs().values().contains("SN240655"));
    }

    @Test
    void statusFilterAppliesForSummarizing() {
        OrderPageQuery query = new OrderPageQuery();
        query.setStatus(ServiceOrderStatus.SUMMARIZING);
        QueryWrapper<ServiceOrder> wrapper = pageWrapper(query);

        assertTrue(wrapper.getSqlSegment().contains("status ="), wrapper.getSqlSegment());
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
