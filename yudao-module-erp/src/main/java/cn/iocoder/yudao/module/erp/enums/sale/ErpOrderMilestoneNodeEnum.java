package cn.iocoder.yudao.module.erp.enums.sale;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 直运销售订单跟单节点。
 */
@Getter
@AllArgsConstructor
public enum ErpOrderMilestoneNodeEnum implements ArrayValuable<Integer> {

    ORDER(10, "下单"),
    PREPARE(20, "备货"),
    INSPECT(30, "验货"),
    BOOKING(40, "订舱"),
    PACKING(50, "装箱"),
    CUSTOMS(60, "报关"),
    DEPARTURE(70, "开船"),
    ARRIVAL(80, "到港"),
    RECEIPT(90, "收款");

    public static final Integer[] ARRAYS = Arrays.stream(values()).map(ErpOrderMilestoneNodeEnum::getCode).toArray(Integer[]::new);

    private final Integer code;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
