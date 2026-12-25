package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.servicedesk.ServiceDocType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单与出库单、退货单、换货单的关联。activeKey 是数据库生成列,实体不映射
 *
 * @TableName service_order_doc
 */
@TableName("service_order_doc")
@Data
public class ServiceOrderDoc {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    @TableField("enterpriseId")
    private Integer enterpriseId;
    @TableField("orderId")
    private Long orderId;
    @TableField("docType")
    private ServiceDocType docType;
    @TableField("docId")
    private Long docId;
    @TableField("docCode")
    private String docCode;
    @TableField("remark")
    private String remark;
    @TableField("revoked")
    private boolean revoked;
    @TableField("createBy")
    private String createBy;
    @TableField("createTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @TableField("revokeBy")
    private String revokeBy;
    @TableField("revokeTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime revokeTime;
}
