package cn.iocoder.yudao.module.erp.service.stock.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 仓库行移动加权：入库改平均单价，出库不改；count 到 0 清零。
 */
public final class ErpStockCostCalculator {

    public static final int SCALE = 6;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private ErpStockCostCalculator() {
    }

    public static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /**
     * (原数量 × 原单价 + 入库数量 × 入库单价) / (原数量 + 入库数量)
     */
    public static BigDecimal weightedAverage(BigDecimal oldCount, BigDecimal oldCost,
                                             BigDecimal inQty, BigDecimal inPrice) {
        BigDecimal qty = nvl(inQty);
        BigDecimal newCount = nvl(oldCount).add(qty);
        if (newCount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return nvl(oldCount).multiply(nvl(oldCost))
                .add(qty.multiply(nvl(inPrice)))
                .divide(newCount, SCALE, ROUNDING);
    }

    /**
     * 从库存拿掉当时按 inPrice 入的 inQty，倒回平均单价。
     */
    public static BigDecimal reverseWeightedAverage(BigDecimal oldCount, BigDecimal oldCost,
                                                    BigDecimal inQty, BigDecimal inPrice) {
        BigDecimal qty = nvl(inQty);
        BigDecimal newCount = nvl(oldCount).subtract(qty);
        if (newCount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal newValue = nvl(oldCount).multiply(nvl(oldCost)).subtract(qty.multiply(nvl(inPrice)));
        if (newValue.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        return newValue.divide(newCount, SCALE, ROUNDING);
    }

    /**
     * 出库后单位成本：剩余为 0 则清零，否则保持出库前单价。
     */
    public static BigDecimal unitCostAfterOutbound(BigDecimal oldCount, BigDecimal oldCost, BigDecimal outQty) {
        if (nvl(oldCount).subtract(nvl(outQty)).compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return nvl(oldCost);
    }

    public static BigDecimal costAmount(BigDecimal qty, BigDecimal unitCost) {
        return nvl(qty).abs().multiply(nvl(unitCost)).setScale(SCALE, ROUNDING);
    }

}
