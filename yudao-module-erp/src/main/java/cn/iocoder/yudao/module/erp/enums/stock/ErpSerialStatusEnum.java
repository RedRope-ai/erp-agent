package cn.iocoder.yudao.module.erp.enums.stock;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * ERP 序列号状态
 *
 * 绑定时机：销售出库审核时 IN_STOCK → SOLD；订单预占仍按数量。
 */
@RequiredArgsConstructor
@Getter
public enum ErpSerialStatusEnum implements ArrayValuable<Integer> {

    IN_STOCK(10, "在库"),
    RESERVED(20, "预占"),
    SOLD(30, "已售"),
    RETURNED(40, "已退");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ErpSerialStatusEnum::getStatus).toArray(Integer[]::new);

    private final Integer status;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
