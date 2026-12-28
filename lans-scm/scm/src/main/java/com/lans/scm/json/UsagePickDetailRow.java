package com.lans.scm.json;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 耗用分析---领用详情行数据(某个货品的领用/退料记录)
 */
@Data
public class UsagePickDetailRow {
    /**
     * 类型 1领用 2退料
     */
    private Integer type;

    /**
     * 时间(领用取 order_item_pick.updateTime,退料取 order_item_pick_return.createTime)
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 数量(领用取 actualCount,退料取 return.count)
     */
    private BigDecimal count;

    /**
     * 备注(领用取领料单 orders_pick.ps,退料取 order_item_pick_return.ps)
     */
    private String remark;
}
