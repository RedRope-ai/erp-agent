package cn.iocoder.yudao.module.erp.enums.finance;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 销售订单付款条款。
 */
@Getter
@AllArgsConstructor
public enum ErpPaymentTermEnum implements ArrayValuable<Integer> {

    TT_DEPOSIT(10, "T/T 定金+尾款"),
    FULL(20, "全款"),
    OTHER(30, "其它");

    public static final Integer[] ARRAYS = Arrays.stream(values()).map(ErpPaymentTermEnum::getType).toArray(Integer[]::new);

    private final Integer type;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
