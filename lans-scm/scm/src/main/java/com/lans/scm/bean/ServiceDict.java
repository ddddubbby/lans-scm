package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.servicedesk.ServiceDictType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 服务字典:处理对策和问题标签,只停用不删除
 *
 * @TableName service_dict
 */
@TableName("service_dict")
@Data
public class ServiceDict {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    @TableField("enterpriseId")
    private Integer enterpriseId;
    @TableField("type")
    private ServiceDictType type;
    @TableField("parentId")
    private long parentId;
    @TableField("name")
    private String name;
    @TableField("needShip")
    private boolean needShip;
    @TableField("needReturn")
    private boolean needReturn;
    @TableField("enabled")
    private boolean enabled;
    @TableField("sort")
    private int sort;
    @TableField("createTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @TableField("updateTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
