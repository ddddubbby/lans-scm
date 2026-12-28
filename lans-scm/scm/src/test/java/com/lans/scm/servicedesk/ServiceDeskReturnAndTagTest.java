package com.lans.scm.servicedesk;

import com.lans.scm.bean.ServiceDict;
import com.lans.scm.bean.ServiceRecord;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static com.lans.scm.servicedesk.ServiceReturnNode.*;
import static org.junit.jupiter.api.Assertions.*;

class ServiceDeskReturnAndTagTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 20, 12, 0);

    private long nextId = 1;

    private ServiceRecord node(int round, ServiceReturnNode node, int day) {
        ServiceRecord record = new ServiceRecord();
        record.setId(nextId++);
        record.setAction(ServiceAction.RETURN_NODE);
        record.setRound(round);
        record.setNode(node);
        record.setOccurTime(day(day));
        return record;
    }

    private static LocalDateTime day(int day) {
        return LocalDateTime.of(2026, 12, day, 9, 0);
    }

    private boolean register(List<ServiceRecord> records, ServiceReturnNode current, ServiceReturnNode target, int day) {
        return ServiceReturnTimeline.of(records, 1).checkRegistration(current, target, day(day), NOW);
    }

    @Test
    void waitingMayGoToTransitOrStraightToReceivedButNoFurther() {
        List<ServiceRecord> records = List.of(node(1, WAITING, 1));
        assertTrue(register(records, WAITING, TRANSIT, 2));
        assertTrue(register(records, WAITING, RECEIVED, 2));
        assertThrows(ServiceDomainException.class, () -> register(records, WAITING, REPAIRED, 2));
        assertThrows(ServiceDomainException.class, () -> register(records, WAITING, SENT, 2));
    }

    @Test
    void reRegisteringAReachedNodeDoesNotAdvanceAndSkippedNodesStayClosed() {
        List<ServiceRecord> direct = List.of(node(1, WAITING, 1), node(1, RECEIVED, 3), node(1, REPAIRED, 5));
        assertFalse(register(direct, REPAIRED, RECEIVED, 4));
        assertFalse(register(direct, REPAIRED, REPAIRED, 6));
        // 直接签收的轮次没有到过"在途"
        assertThrows(ServiceDomainException.class, () -> register(direct, REPAIRED, TRANSIT, 2));
    }

    @Test
    void occurTimeStaysBetweenNeighbouringNodesAndNotInTheFuture() {
        List<ServiceRecord> records = List.of(node(1, WAITING, 1), node(1, TRANSIT, 3), node(1, RECEIVED, 5));
        assertThrows(ServiceDomainException.class, () -> register(records, RECEIVED, REPAIRED, 4));
        assertTrue(register(records, RECEIVED, REPAIRED, 5));
        assertThrows(ServiceDomainException.class, () -> register(records, RECEIVED, REPAIRED, 25));
        assertThrows(ServiceDomainException.class, () -> register(records, RECEIVED, TRANSIT, 6));
        assertFalse(register(records, RECEIVED, TRANSIT, 2));
    }

    @Test
    void onlyTheLatestRecordOfTheSameRoundBounds() {
        List<ServiceRecord> records = List.of(
                node(2, RECEIVED, 15),
                node(1, WAITING, 1), node(1, RECEIVED, 10), node(1, RECEIVED, 4));
        assertTrue(register(records, RECEIVED, REPAIRED, 5), "更正签收时间后按新时间判断,其他轮不影响");
    }

    private static ServiceDict tag(long id, long parentId, String name, boolean enabled) {
        ServiceDict dict = new ServiceDict();
        dict.setId(id);
        dict.setType(ServiceDictType.TAG);
        dict.setParentId(parentId);
        dict.setName(name);
        dict.setEnabled(enabled);
        return dict;
    }

    @Test
    void tagPathRequiresEveryAncestorEnabled() {
        ServiceTagTree tree = new ServiceTagTree(List.of(
                tag(1, 0, "硬件问题", true), tag(2, 1, "电源问题", true),
                tag(3, 0, "软件问题", false), tag(4, 3, "固件", true)));
        assertEquals("硬件问题 / 电源问题", tree.selectablePath(2));
        assertThrows(ServiceDomainException.class, () -> tree.selectablePath(4));
        assertThrows(ServiceDomainException.class, () -> tree.selectablePath(99));
    }

    @Test
    void tagCannotMoveUnderItselfOrExceedThreeLevels() {
        ServiceTagTree tree = new ServiceTagTree(List.of(
                tag(1, 0, "A", true), tag(2, 1, "A1", true), tag(3, 2, "A11", true),
                tag(4, 0, "B", true), tag(5, 4, "B1", true)));
        assertThrows(ServiceDomainException.class, () -> tree.checkParent(1L, 1));
        assertThrows(ServiceDomainException.class, () -> tree.checkParent(1L, 3));
        assertThrows(ServiceDomainException.class, () -> tree.checkParent(null, 3), "第四级");
        assertThrows(ServiceDomainException.class, () -> tree.checkParent(4L, 2), "带着子级移动超过三级");
        assertThrows(ServiceDomainException.class, () -> tree.checkParent(null, 99));
        tree.checkParent(4L, 1);
        tree.checkParent(null, 2);
        tree.checkParent(3L, 0);
    }
}
