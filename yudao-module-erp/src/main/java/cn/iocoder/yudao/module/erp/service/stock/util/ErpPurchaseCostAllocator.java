package cn.iocoder.yudao.module.erp.service.stock.util;

import cn.iocoder.yudao.module.erp.enums.stock.ErpCostAllocateTypeEnum;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 采购入库其它费用分摊：行上 6 位 HALF_UP，尾差记入最后一个有正基数的行。
 */
public final class ErpPurchaseCostAllocator {

    private ErpPurchaseCostAllocator() {
    }

    /**
     * @return 与 items 等长的各行分摊额；费用为 0 则全 0
     * @throws IllegalArgumentException 费用 &gt; 0 但基数合计为 0（整单没货却有运费）
     */
    public static List<BigDecimal> allocate(BigDecimal otherPrice, List<BigDecimal> bases,
                                            ErpCostAllocateTypeEnum type) {
        int n = bases == null ? 0 : bases.size();
        List<BigDecimal> result = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            result.add(BigDecimal.ZERO);
        }
        BigDecimal fee = ErpStockCostCalculator.nvl(otherPrice);
        if (n == 0 || fee.compareTo(BigDecimal.ZERO) == 0) {
            return result;
        }
        ErpCostAllocateTypeEnum allocateType = type != null ? type : ErpCostAllocateTypeEnum.DEFAULT;
        BigDecimal total = BigDecimal.ZERO;
        int lastPositive = -1;
        for (int i = 0; i < n; i++) {
            BigDecimal base = ErpStockCostCalculator.nvl(bases.get(i));
            if (base.compareTo(BigDecimal.ZERO) > 0) {
                total = total.add(base);
                lastPositive = i;
            }
        }
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(allocateType.name());
        }
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < n; i++) {
            BigDecimal base = ErpStockCostCalculator.nvl(bases.get(i));
            if (base.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal share = fee.multiply(base)
                    .divide(total, ErpStockCostCalculator.SCALE, ErpStockCostCalculator.ROUNDING);
            result.set(i, share);
            allocated = allocated.add(share);
        }
        result.set(lastPositive, result.get(lastPositive).add(fee.subtract(allocated)));
        return result;
    }

    /**
     * 行入库单位成本 = (成交额 + 分摊费用) / 数量，6 位。
     */
    public static BigDecimal inboundUnitCost(BigDecimal productPrice, BigDecimal count, BigDecimal allocatedFee) {
        BigDecimal qty = ErpStockCostCalculator.nvl(count);
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            return ErpStockCostCalculator.nvl(productPrice);
        }
        return ErpStockCostCalculator.nvl(productPrice).multiply(qty)
                .add(ErpStockCostCalculator.nvl(allocatedFee))
                .divide(qty, ErpStockCostCalculator.SCALE, ErpStockCostCalculator.ROUNDING);
    }

}
