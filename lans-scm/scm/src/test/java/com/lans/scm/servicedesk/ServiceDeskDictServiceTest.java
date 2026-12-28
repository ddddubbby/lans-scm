package com.lans.scm.servicedesk;

import com.lans.scm.bean.ServiceDict;
import com.lans.scm.mapper.ServiceDictMapper;
import com.lans.scm.service.impl.ServiceDictServiceImpl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class ServiceDeskDictServiceTest {
    private static final ServiceActor ACTOR = new ServiceActor(1001, "王主管", 9003, true);

    private ServicePermissionGuard guard;
    private ServiceDictMapper dictMapper;
    private PlatformTransactionManager transactionManager;
    private ServiceDictServiceImpl service;

    private long nextDictId = 1;

    @BeforeAll
    static void initTableInfo() {
        ServiceDeskTestSupport.initTableInfo();
    }

    @BeforeEach
    void setUp() {
        guard = mock(ServicePermissionGuard.class);
        dictMapper = mock(ServiceDictMapper.class);
        transactionManager = mock(PlatformTransactionManager.class);
        service = new ServiceDictServiceImpl();
        ReflectionTestUtils.setField(service, "guard", guard);
        ReflectionTestUtils.setField(service, "dictMapper", dictMapper);
        ReflectionTestUtils.setField(service, "transactionManager", transactionManager);

        when(guard.require(ServiceMenu.ORDER, ServiceMenu.SETTING, ServiceMenu.REPORT)).thenReturn(ACTOR);
        when(transactionManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
    }

    @Test
    void firstReadLocksEnterpriseThenRechecksAndSeedsElevenRows() {
        ServiceDict row = new ServiceDict();
        row.setName("线上服务");
        when(dictMapper.selectCount(any())).thenReturn(0L, 0L);
        when(dictMapper.lockEnterprise(9003)).thenReturn(9003);
        when(dictMapper.insert(any(ServiceDict.class))).thenAnswer(inv -> {
            inv.getArgument(0, ServiceDict.class).setId(nextDictId++);
            return 1;
        });
        when(dictMapper.selectList(any())).thenReturn(List.of(row));

        List<ServiceDict> result = service.list(null);

        assertEquals(List.of(row), result);
        InOrder order = inOrder(dictMapper);
        order.verify(dictMapper).selectCount(any());
        order.verify(dictMapper).lockEnterprise(9003);
        order.verify(dictMapper).selectCount(any());
        order.verify(dictMapper, times(11)).insert(any(ServiceDict.class));
        verify(transactionManager).commit(any());
        verify(transactionManager, never()).rollback(any());
    }

    @Test
    void existingTenantSkipsLockAndSeed() {
        when(dictMapper.selectCount(any())).thenReturn(11L);
        when(dictMapper.selectList(any())).thenReturn(List.of());

        service.list(ServiceDictType.MEASURE);

        verify(dictMapper, never()).lockEnterprise(anyInt());
        verify(dictMapper, never()).insert(any(ServiceDict.class));
        verifyNoInteractions(transactionManager);
    }

    @Test
    void waitingReaderSeesWinnerRowsAfterLockAndNeverReturnsEmpty() {
        ServiceDict row = new ServiceDict();
        row.setName("线上服务");
        // 进入前看到 0 行;排队拿到锁后赢家已提交,复查到 11 行
        when(dictMapper.selectCount(any())).thenReturn(0L, 11L);
        when(dictMapper.lockEnterprise(9003)).thenReturn(9003);
        when(dictMapper.selectList(any())).thenReturn(List.of(row));

        List<ServiceDict> result = service.list(ServiceDictType.MEASURE);

        assertEquals(1, result.size());
        verify(dictMapper).lockEnterprise(9003);
        verify(dictMapper, never()).insert(any(ServiceDict.class));
        verify(transactionManager).commit(any());
    }

    @Test
    void duplicateKeyFallbackStillReturnsRowsReadAfterCatch() {
        ServiceDict row = new ServiceDict();
        row.setName("线上服务");
        when(dictMapper.selectCount(any())).thenReturn(0L, 0L);
        when(dictMapper.lockEnterprise(9003)).thenReturn(9003);
        when(dictMapper.insert(any(ServiceDict.class))).thenThrow(new DuplicateKeyException("dup"));
        when(dictMapper.selectList(any())).thenReturn(List.of(row));

        List<ServiceDict> result = assertDoesNotThrow(() -> service.list(null));

        assertEquals(List.of(row), result);
        verify(transactionManager).rollback(any());
    }
}
