package cn.iocoder.yudao.module.erp.service.stock.bo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 一次库存数量变更对应的成本快照。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErpStockCostSnapshot {

    /**
     * 本次入/出库使用的单位成本：入库=本次入库价，出库=出库前平均价
     */
    private BigDecimal costPrice;
    /**
     * 本次成本金额 = 数量绝对值 × costPrice
     */
    private BigDecimal costAmount;
    /**
     * 更新后现存量
     */
    private BigDecimal countAfter;
    /**
     * 更新后单位成本
     */
    private BigDecimal unitCostAfter;

}
