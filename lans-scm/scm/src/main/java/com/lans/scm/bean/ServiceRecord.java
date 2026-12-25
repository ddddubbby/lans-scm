package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.lans.scm.servicedesk.ServiceAction;
import com.lans.scm.servicedesk.ServiceReturnNode;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 处理记录,只插入
 *
 * @TableName service_record
 */
@TableName("service_record")
@Data
public class ServiceRecord {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    @TableField("enterpriseId")
    private Integer enterpriseId;
    @TableField("orderId")
    private Long orderId;
    @TableField("action")
    private ServiceAction action;
    @TableField("content")
    private String content;

    /**图片 JSON 数组。默认查询不带出,按记录单独读取*/
    @JsonIgnore
    @TableField(value = "images", select = false)
    private String images;
    @TableField("imageCount")
    private int imageCount;

    @TableField("`round`")
    private Integer round;
    @TableField("node")
    private ServiceReturnNode node;
    @TableField("trackingNo")
    private String trackingNo;
    @TableField("dueDate")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dueDate;
    @TableField("occurTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime occurTime;

    @TableField("operatorId")
    private Integer operatorId;
    @TableField("operatorName")
    private String operatorName;
    @TableField("createTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
