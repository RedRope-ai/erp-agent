package cn.iocoder.yudao.module.erp.enums.stock;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 采购入库其它费用分摊方式。本阶段默认按数量。
 */
@Getter
@AllArgsConstructor
public enum ErpCostAllocateTypeEnum {

    QTY(1, "按数量"),
    AMOUNT(2, "按金额");

    public static final ErpCostAllocateTypeEnum DEFAULT = QTY;

    private final Integer type;
    private final String name;

}
