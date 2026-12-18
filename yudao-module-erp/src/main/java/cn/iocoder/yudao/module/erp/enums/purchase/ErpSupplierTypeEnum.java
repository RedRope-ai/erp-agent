package cn.iocoder.yudao.module.erp.enums.purchase;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * ERP 供应商类型：工厂 / 货代 / 其他。货代也走供应商表，运费费率关联供应商 id。
 */
@RequiredArgsConstructor
@Getter
public enum ErpSupplierTypeEnum implements ArrayValuable<Integer> {

    FACTORY(10, "工厂"),
    FORWARDER(20, "货代"),
    OTHER(30, "其他");

    public static final Integer[] ARRAYS = Arrays.stream(values())
            .map(ErpSupplierTypeEnum::getType).toArray(Integer[]::new);

    private final Integer type;
    private final String name;

    @Override
    public Integer[] array() {
        return ARRAYS;
    }

}
