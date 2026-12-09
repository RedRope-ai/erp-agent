package cn.iocoder.yudao.module.erp.service.stock.util;

import cn.iocoder.yudao.module.erp.enums.stock.ErpCostAllocateTypeEnum;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 采购入库其它费用按数量分摊：6 位 HALF_UP，尾差进最后正基数行。
 */
public class ErpPurchaseCostAllocatorTest {

    @Test
    public void testAllocate_byQtyRemainderOnLast() {
        List<BigDecimal> shares = ErpPurchaseCostAllocator.allocate(
                new BigDecimal("10"),
                List.of(new BigDecimal("1"), new BigDecimal("2")),
                ErpCostAllocateTypeEnum.QTY);
        assertEquals(new BigDecimal("3.333333"), shares.get(0));
        assertEquals(new BigDecimal("6.666667"), shares.get(1));
        assertEquals(new BigDecimal("10.000000"), shares.get(0).add(shares.get(1)));
    }

    @Test
    public void testAllocate_zeroFeeReturnsZeros() {
        List<BigDecimal> shares = ErpPurchaseCostAllocator.allocate(
                BigDecimal.ZERO, List.of(new BigDecimal("5")), ErpCostAllocateTypeEnum.QTY);
        assertEquals(1, shares.size());
        assertEquals(BigDecimal.ZERO, shares.get(0));
    }

    @Test
    public void testAllocate_zeroQtyWithFeeThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                ErpPurchaseCostAllocator.allocate(new BigDecimal("8"),
                        List.of(BigDecimal.ZERO, BigDecimal.ZERO), ErpCostAllocateTypeEnum.QTY));
    }

    @Test
    public void testInboundUnitCost_includesAllocatedFee() {
        BigDecimal unit = ErpPurchaseCostAllocator.inboundUnitCost(
                new BigDecimal("10"), new BigDecimal("2"), new BigDecimal("4"));
        assertEquals(new BigDecimal("12.000000"), unit);
    }

}
