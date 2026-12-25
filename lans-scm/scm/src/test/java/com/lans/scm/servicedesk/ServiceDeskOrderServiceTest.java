package com.lans.scm.servicedesk;

import com.lans.scm.bean.*;
import com.lans.scm.mapper.*;
import com.lans.scm.service.impl.ServiceOrderServiceImpl;
import com.lans.scm.service.impl.ServiceOrderTransitions;
import com.lans.scm.service.impl.ServiceSerialLookup;
import com.lans.scm.servicedesk.dto.AssignRequest;
import com.lans.scm.servicedesk.dto.MeasureRequest;
import com.lans.scm.servicedesk.dto.OrderForm;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ServiceDeskOrderServiceTest {
    private static final ServiceActor ACTOR = new ServiceActor(1001, "王主管", 9001, true);

    private ServicePermissionGuard guard;
    private ServiceOrderTransitions transitions;
    private ServiceSerialLookup serialLookup;
    private ServiceOrderMapper orderMapper;
    private ServiceRecordMapper recordMapper;
    private ServiceDictMapper dictMapper;
    private CustomerMapper customerMapper;
    private UserMapper userMapper;
    private ServiceOrderServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        ServiceDeskTestSupport.initTableInfo();
    }

    @BeforeEach
    void setUp() {
        guard = mock(ServicePermissionGuard.class);
        transitions = mock(ServiceOrderTransitions.class);
        serialLookup = mock(ServiceSerialLookup.class);
        orderMapper = mock(ServiceOrderMapper.class);
        recordMapper = mock(ServiceRecordMapper.class);
        dictMapper = mock(ServiceDictMapper.class);
        customerMapper = mock(CustomerMapper.class);
        userMapper = mock(UserMapper.class);

        service = new ServiceOrderServiceImpl();
        ReflectionTestUtils.setField(service, "guard", guard);
        ReflectionTestUtils.setField(service, "transitions", transitions);
        ReflectionTestUtils.setField(service, "serialLookup", serialLookup);
        ReflectionTestUtils.setField(service, "orderMapper", orderMapper);
        ReflectionTestUtils.setField(service, "recordMapper", recordMapper);
        ReflectionTestUtils.setField(service, "dictMapper", dictMapper);
        ReflectionTestUtils.setField(service, "customerMapper", customerMapper);
        ReflectionTestUtils.setField(service, "userMapper", userMapper);

        when(guard.require(ServiceMenu.ORDER)).thenReturn(ACTOR);
    }

    private static ServiceOrder order(long id, int assigneeId, Long measureId) {
        ServiceOrder order = new ServiceOrder();
        order.setId(id);
        order.setEnterpriseId(9001);
        order.setStatus(ServiceOrderStatus.PROCESSING);
        order.setAssigneeId(assigneeId);
        order.setAssigneeName("原责任人");
        order.setMeasureId(measureId);
        order.setMeasureName("原对策");
        return order;
    }

    private static ServiceOrder copy(ServiceOrder before) {
        ServiceOrder after = new ServiceOrder();
        BeanUtils.copyProperties(before, after);
        return after;
    }

    private static User activeUser(int id, int enterpriseId) {
        User user = new User();
        user.setId(id);
        user.setNickname("陈芳");
        user.setUsername("chenfang");
        user.setEnterpriseId(enterpriseId);
        user.setDeleteStatus(0);
        ReflectionTestUtils.setField(user, "enabled", true);
        return user;
    }

    private static ServiceDict measure(long id, boolean needShip, boolean needReturn) {
        ServiceDict dict = new ServiceDict();
        dict.setId(id);
        dict.setName("对策" + id);
        dict.setType(ServiceDictType.MEASURE);
        dict.setEnabled(true);
        dict.setNeedShip(needShip);
        dict.setNeedReturn(needReturn);
        return dict;
    }

    private void arrangeAssign(ServiceOrder before, AssignRequest request) {
        when(transitions.begin(eq(ServiceAction.ASSIGN), eq(request), eq(ACTOR), isNull()))
                .thenReturn(new ServiceOrderTransitions.Transition(ServiceAction.ASSIGN, ACTOR, before, copy(before)));
    }

    private void arrangeMeasure(ServiceOrder before, MeasureRequest request, ServiceDict measure) {
        when(transitions.begin(eq(ServiceAction.CHANGE_MEASURE), eq(request), eq(ACTOR), isNull()))
                .thenReturn(new ServiceOrderTransitions.Transition(ServiceAction.CHANGE_MEASURE, ACTOR, before, copy(before)));
        when(dictMapper.selectOne(any())).thenReturn(measure);
    }

    @Test
    void assignRejectsCurrentAssignee() {
        ServiceOrder before = order(1L, 1002, null);
        AssignRequest request = new AssignRequest(1L, 0, 1002, "再派一次");
        arrangeAssign(before, request);

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.assign(request));
        assertEquals("该工单当前已由该员工负责", ex.getMessage());
        verify(transitions, never()).commit(any());
        verify(userMapper, never()).selectById(any());
    }

    @Test
    void assignRejectsInactiveDeletedOrOtherTenantUser() {
        for (User bad : new User[]{null, activeUser(1002, 9002), inactive(activeUser(1002, 9001)),
                deleted(activeUser(1002, 9001))}) {
            ServiceOrder before = order(1L, 1001, null);
            AssignRequest request = new AssignRequest(1L, 0, 1002, "改派");
            arrangeAssign(before, request);
            when(userMapper.selectById(1002)).thenReturn(bad);

            ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.assign(request));
            assertEquals("请选择本企业在职的责任人", ex.getMessage());
            verify(transitions, never()).commit(any());
        }
        verify(guard, never()).userHasMenu(any(), any(), any());
    }

    private static User inactive(User user) {
        ReflectionTestUtils.setField(user, "enabled", false);
        return user;
    }

    private static User deleted(User user) {
        user.setDeleteStatus(1);
        return user;
    }

    @Test
    void assignRejectsUserWithoutServiceOrderMenuEvenIfRoleExists() {
        ServiceOrder before = order(1L, 1001, null);
        AssignRequest request = new AssignRequest(1L, 0, 1005, "改派给周婷");
        arrangeAssign(before, request);
        when(userMapper.selectById(1005)).thenReturn(activeUser(1005, 9001));
        when(guard.userHasMenu(1005, 9001, ServiceMenu.ORDER)).thenReturn(false);

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.assign(request));
        assertEquals("接手人没有服务工单权限", ex.getMessage());
        verify(guard).userHasMenu(1005, 9001, ServiceMenu.ORDER);
        verify(transitions, never()).commit(any());
    }

    @Test
    void assignAcceptsActiveUserWithServiceOrderMenu() {
        ServiceOrder before = order(1L, 1001, null);
        AssignRequest request = new AssignRequest(1L, 0, 1002, "请跟进");
        arrangeAssign(before, request);
        when(userMapper.selectById(1002)).thenReturn(activeUser(1002, 9001));
        when(guard.userHasMenu(1002, 9001, ServiceMenu.ORDER)).thenReturn(true);
        ServiceOrderTransitions.Transition transition =
                new ServiceOrderTransitions.Transition(ServiceAction.ASSIGN, ACTOR, before, copy(before));
        when(transitions.begin(eq(ServiceAction.ASSIGN), eq(request), eq(ACTOR), isNull())).thenReturn(transition);

        assertEquals(1L, service.assign(request));
        assertEquals(1002, transition.after().getAssigneeId());
        assertEquals("陈芳", transition.after().getAssigneeName());
        verify(transitions).commit(transition);
    }

    @Test
    void changeMeasureRejectsSameLogisticsMeasureWithRoundHint() {
        for (ServiceDict same : new ServiceDict[]{measure(5L, true, false), measure(5L, false, true),
                measure(5L, true, true)}) {
            ServiceOrder before = order(1L, 1001, 5L);
            MeasureRequest request = new MeasureRequest(1L, 0, 5L, null, "再选一次");
            arrangeMeasure(before, request, same);

            ServiceDomainException ex = assertThrows(ServiceDomainException.class,
                    () -> service.changeMeasure(request));
            assertEquals("当前已是该对策，如需再次办理请使用「再来一轮」", ex.getMessage());
            verify(transitions, never()).commit(any());
        }
    }

    @Test
    void changeMeasureRejectsSamePlainMeasure() {
        ServiceOrder before = order(1L, 1001, 5L);
        MeasureRequest request = new MeasureRequest(1L, 0, 5L, null, "再选一次");
        arrangeMeasure(before, request, measure(5L, false, false));

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.changeMeasure(request));
        assertEquals("当前已是该处理对策", ex.getMessage());
        verify(transitions, never()).commit(any());
    }

    @Test
    void changeMeasureStillAllowsSwitchingToAnotherMeasure() {
        ServiceOrder before = order(1L, 1001, 5L);
        MeasureRequest request = new MeasureRequest(1L, 0, 6L, null, null);
        arrangeMeasure(before, request, measure(6L, false, false));
        ServiceOrderTransitions.Transition transition =
                new ServiceOrderTransitions.Transition(ServiceAction.CHANGE_MEASURE, ACTOR, before, copy(before));
        when(transitions.begin(eq(ServiceAction.CHANGE_MEASURE), eq(request), eq(ACTOR), isNull())).thenReturn(transition);

        assertEquals(1L, service.changeMeasure(request));
        assertEquals(6L, transition.after().getMeasureId());
        verify(transitions).commit(transition);
    }

    private static OrderForm infoForm(long id, String serialCode, String goodsName) {
        return new OrderForm(id, 0, null, "客户", "张伟", "13957100001", serialCode, goodsName,
                ServiceType.REPAIR, "问题", null);
    }

    private static ServiceOrder infoOrder(long id, String serialCode, String goodsName, Long serialProductId) {
        ServiceOrder order = order(id, 1001, null);
        order.setVersion(0);
        order.setSerialCode(serialCode);
        order.setGoodsName(goodsName);
        order.setSerialProductId(serialProductId);
        order.setCustomerName("客户");
        order.setLinkman("张伟");
        order.setLinkphone("13957100001");
        order.setServiceType(ServiceType.REPAIR);
        order.setProblem("问题");
        return order;
    }

    private ServiceOrderTransitions.Transition arrangeUpdateInfo(ServiceOrder before, OrderForm request) {
        ServiceOrderTransitions.Transition transition = new ServiceOrderTransitions.Transition(
                ServiceAction.UPDATE_INFO, ACTOR, before, copy(before));
        when(transitions.begin(eq(ServiceAction.UPDATE_INFO), eq(request), eq(ACTOR), isNull())).thenReturn(transition);
        return transition;
    }

    @Test
    void updateInfoRelinksNullSerialProductWhenNormalizedSerialUnchanged() {
        ServiceOrder before = infoOrder(1L, "SN240888", "手填货品", null);
        OrderForm request = infoForm(1L, "sn 240888", "手填货品");
        ServiceOrderTransitions.Transition transition = arrangeUpdateInfo(before, request);
        TaskSerialProduct product = new TaskSerialProduct();
        product.setId(8102L);
        product.setGoodsName("TCS-150 工业台秤");
        when(serialLookup.findUnique("sn 240888", "SN240888", 9001)).thenReturn(product);

        assertTrue(service.updateInfo(request), "补上货品档案关联应算真实改动并持久化");
        assertEquals(8102L, transition.after().getSerialProductId());
        assertEquals("手填货品", transition.after().getGoodsName(), "已有货品名称不被覆盖");
        verify(transitions).commit(transition);
        verify(transitions).addRecord(eq(transition), anyString());
    }

    @Test
    void updateInfoFillsBlankGoodsNameWhenRelinkingNullSerialProduct() {
        ServiceOrder before = infoOrder(1L, "SN240888", null, null);
        OrderForm request = infoForm(1L, "sn 240888", "");
        ServiceOrderTransitions.Transition transition = arrangeUpdateInfo(before, request);
        TaskSerialProduct product = new TaskSerialProduct();
        product.setId(8102L);
        product.setGoodsName("TCS-150 工业台秤");
        when(serialLookup.findUnique("sn 240888", "SN240888", 9001)).thenReturn(product);

        assertTrue(service.updateInfo(request));
        assertEquals(8102L, transition.after().getSerialProductId());
        assertEquals("TCS-150 工业台秤", transition.after().getGoodsName());
        verify(transitions).commit(transition);
    }

    @Test
    void updateInfoKeepsExistingSerialProductWhenNormalizedSerialUnchanged() {
        ServiceOrder before = infoOrder(1L, "SN240888", "原货品", 8102L);
        OrderForm request = infoForm(1L, "sn 240888", "另一个货品");
        ServiceOrderTransitions.Transition transition = arrangeUpdateInfo(before, request);

        assertFalse(service.updateInfo(request));
        assertEquals(8102L, transition.after().getSerialProductId());
        assertEquals("原货品", transition.after().getGoodsName());
        verify(serialLookup, never()).findUnique(any(), any(), anyInt());
        verify(transitions, never()).commit(any());
    }

    private static OrderForm form(Integer customerId) {
        return new OrderForm(null, null, customerId, "手填客户", null, null, null, null,
                ServiceType.REPAIR, "问题", null);
    }

    @Test
    void createRejectsNonPositiveCustomerIdInsteadOfSilentlyFallingBackToManualName() {
        for (Integer bad : new Integer[]{0, -1, -500}) {
            ServiceDomainException ex = assertThrows(ServiceDomainException.class,
                    () -> service.create(form(bad)));
            assertEquals("客户不存在", ex.getMessage());
            verify(customerMapper, never()).selectOne(any());
            verify(orderMapper, never()).insert(any(ServiceOrder.class));
        }
    }

    @Test
    void createRejectsPositiveCustomerIdOutsideCurrentEnterprise() {
        when(customerMapper.selectOne(any())).thenReturn(null);
        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.create(form(6001)));
        assertEquals("客户不存在", ex.getMessage());
        verify(orderMapper, never()).insert(any(ServiceOrder.class));
    }

    @Test
    void createStillResolvesValidArchiveCustomer() {
        Customer customer = new Customer();
        customer.setId(5001);
        customer.setName("杭州精衡仪器有限公司");
        when(customerMapper.selectOne(any())).thenReturn(customer);
        doAnswer(inv -> {
            inv.getArgument(0, ServiceOrder.class).setId(88L);
            return 1;
        }).when(orderMapper).insert(any(ServiceOrder.class));

        assertEquals(88L, service.create(form(5001)));
        verify(orderMapper).insert(argThat(o -> o.getCustomerId() != null && o.getCustomerId() == 5001
                && "杭州精衡仪器有限公司".equals(o.getCustomerName())));
    }
}
