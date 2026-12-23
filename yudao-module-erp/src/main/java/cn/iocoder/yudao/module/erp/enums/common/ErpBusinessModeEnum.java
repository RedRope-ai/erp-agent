package cn.iocoder.yudao.module.erp.enums.common;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * ERP 业务模式：普通走预占/在途；直运货不进自有仓，过账时直发仓一进一出净 0。
 */
@Getter
@AllArgsConstructor
public enum ErpBusinessModeEnum implements ArrayValuable<Integer> {

    NORMAL(10, "普通"),
    DROPSHIP(20, "直运");

    public static final Integer[] ARRAYS = Arrays.stream(values()).map(ErpBusinessModeEnum::getMode).toArray(Integer[]::new);

    private final Integer mode;
    private final String name;

    public static boolean isDropship(Integer mode) {
        return DROPSHIP.getMode().equals(mode);
    }

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
