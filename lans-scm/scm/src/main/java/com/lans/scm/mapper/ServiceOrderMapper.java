package com.lans.scm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lans.scm.bean.ServiceOrder;
import com.lans.scm.servicedesk.ServiceOrderStatus;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ServiceOrderMapper extends BaseMapper<ServiceOrder> {

    /**
     * 乐观锁更新:版本、原状态(以及责任人动作的原责任人)都没变才写入,version 加 1。
     * 返回 0 表示工单已被他人更新。
     */
    @Update("<script>UPDATE service_order SET "
            + "customerId = #{o.customerId}, customerName = #{o.customerName}, linkman = #{o.linkman}, linkphone = #{o.linkphone}, "
            + "serialCode = #{o.serialCode}, serialProductId = #{o.serialProductId}, goodsName = #{o.goodsName}, "
            + "serviceType = #{o.serviceType}, problem = #{o.problem}, status = #{o.status}, "
            + "assigneeId = #{o.assigneeId}, assigneeName = #{o.assigneeName}, "
            + "measureId = #{o.measureId}, measureName = #{o.measureName}, needShip = #{o.needShip}, needReturn = #{o.needReturn}, "
            + "shipRound = #{o.shipRound}, shipDueDate = #{o.shipDueDate}, shipNo = #{o.shipNo}, shippedTime = #{o.shippedTime}, "
            + "returnRound = #{o.returnRound}, returnNode = #{o.returnNode}, returnInNo = #{o.returnInNo}, "
            + "returnOutNo = #{o.returnOutNo}, returnNodeTime = #{o.returnNodeTime}, "
            + "faultCause = #{o.faultCause}, summary = #{o.summary}, tagId = #{o.tagId}, tagName = #{o.tagName}, "
            + "statQuality = #{o.statQuality}, statTraining = #{o.statTraining}, "
            + "statCalibration = #{o.statCalibration}, statRepair = #{o.statRepair}, "
            + "warranty = #{o.warranty}, feeAmount = #{o.feeAmount}, feeRemark = #{o.feeRemark}, "
            + "closeTime = #{o.closeTime}, updateTime = #{o.updateTime}, updateBy = #{o.updateBy}, "
            + "version = version + 1 "
            + "WHERE id = #{o.id} AND enterpriseId = #{o.enterpriseId} "
            + "AND version = #{expectedVersion} AND status = #{expectedStatus}"
            + "<if test='expectedAssigneeId != null'> AND assigneeId = #{expectedAssigneeId}</if>"
            + "</script>")
    int updateGuarded(@Param("o") ServiceOrder next,
                      @Param("expectedVersion") int expectedVersion,
                      @Param("expectedStatus") ServiceOrderStatus expectedStatus,
                      @Param("expectedAssigneeId") Integer expectedAssigneeId);
}
