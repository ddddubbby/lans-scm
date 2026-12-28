package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.servicedesk.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 服务工单。只存当前这一轮的寄件和返厂进度,历史在 service_record
 *
 * @TableName service_order
 */
@TableName("service_order")
@Data
public class ServiceOrder {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    @TableField("enterpriseId")
    private Integer enterpriseId;

    @TableField("customerId")
    private Integer customerId;
    @TableField("customerName")
    private String customerName;
    @TableField("linkman")
    private String linkman;
    @TableField("linkphone")
    private String linkphone;

    /**统一格式后的机器号*/
    @TableField("serialCode")
    private String serialCode;
    @TableField("serialProductId")
    private Long serialProductId;
    @TableField("goodsName")
    private String goodsName;

    @TableField("serviceType")
    private ServiceType serviceType;
    @TableField("problem")
    private String problem;
    @TableField("status")
    private ServiceOrderStatus status;

    @TableField("creatorId")
    private Integer creatorId;
    @TableField("assigneeId")
    private Integer assigneeId;
    @TableField("assigneeName")
    private String assigneeName;

    /**对策快照,改服务字典不影响已有工单*/
    @TableField("measureId")
    private Long measureId;
    @TableField("measureName")
    private String measureName;
    @TableField("needShip")
    private boolean needShip;
    @TableField("needReturn")
    private boolean needReturn;

    @TableField("shipRound")
    private int shipRound;
    @TableField("shipDueDate")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate shipDueDate;
    @TableField("shipNo")
    private String shipNo;
    @TableField("shippedTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime shippedTime;

    @TableField("returnRound")
    private int returnRound;
    @TableField("returnNode")
    private ServiceReturnNode returnNode;
    @TableField("returnInNo")
    private String returnInNo;
    @TableField("returnOutNo")
    private String returnOutNo;
    @TableField("returnNodeTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime returnNodeTime;

    @TableField("faultCause")
    private String faultCause;
    @TableField("summary")
    private String summary;
    @TableField("tagId")
    private Long tagId;
    /**标签完整路径快照*/
    @TableField("tagName")
    private String tagName;

    @TableField("statQuality")
    private boolean statQuality;
    @TableField("statTraining")
    private boolean statTraining;
    @TableField("statCalibration")
    private boolean statCalibration;
    @TableField("statRepair")
    private boolean statRepair;

    @TableField("warranty")
    private ServiceWarranty warranty;
    @TableField("feeAmount")
    private BigDecimal feeAmount;
    @TableField("feeRemark")
    private String feeRemark;

    @TableField("version")
    private Integer version;
    @TableField("closeTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime closeTime;
    @TableField("createTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @TableField("createBy")
    private String createBy;
    @TableField("updateTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    @TableField("updateBy")
    private String updateBy;

    public String getCode() {
        return ServiceOrderCode.format(id);
    }

    /**寄件未办完*/
    public boolean isShipOpen() {
        return shipDueDate != null && shippedTime == null;
    }

    /**返厂未办完*/
    public boolean isReturnOpen() {
        return returnNode != null && returnNode != ServiceReturnNode.SENT;
    }

    /**到期未寄*/
    public boolean isOverdue() {
        return status == ServiceOrderStatus.PROCESSING && isShipOpen() && shipDueDate.isBefore(ServiceClock.today());
    }
}
