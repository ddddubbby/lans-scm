package com.lans.scm.servicedesk.dto;

import java.math.BigDecimal;

/**
 * @param returnQty      出库单明细的已退数量
 * @param oldGoodsName   换货单换下的货品
 * @param oldSerialCodes 换货单换下的序列号
 */
public record DocLine(String goodsName, String goodsSpec, String goodsUnit, BigDecimal qty, BigDecimal price,
                      BigDecimal sum, String serialCodes, BigDecimal returnQty, String oldGoodsName,
                      String oldSerialCodes) {
}
