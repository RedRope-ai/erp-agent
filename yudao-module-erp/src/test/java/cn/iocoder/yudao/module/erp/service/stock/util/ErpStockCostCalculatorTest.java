package cn.iocoder.yudao.module.erp.service.stock.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 仓库行移动加权公式：6 位 HALF_UP。
 */
public class ErpStockCostCalculatorTest {

    @Test
    public void testWeightedAverage_mixesOldAndNew() {
        BigDecimal result = ErpStockCostCalculator.weightedAverage(
                new BigDecimal("10"), new BigDecimal("5"),
                new BigDecimal("10"), new BigDecimal("7"));
        assertEquals(new BigDecimal("6.000000"), result);
    }

    @Test
    public void testWeightedAverage_emptyStockTakesInboundPrice() {
        BigDecimal result = ErpStockCostCalculator.weightedAverage(
                BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("4"), new BigDecimal("8.5"));
        assertEquals(new BigDecimal("8.500000"), result);
    }

    @Test
    public void testReverseWeightedAverage_undoesInbound() {
        BigDecimal result = ErpStockCostCalculator.reverseWeightedAverage(
                new BigDecimal("20"), new BigDecimal("6"),
                new BigDecimal("10"), new BigDecimal("7"));
        assertEquals(new BigDecimal("5.000000"), result);
    }

    @Test
    public void testReverseWeightedAverage_clearsWhenEmpty() {
        BigDecimal result = ErpStockCostCalculator.reverseWeightedAverage(
                new BigDecimal("10"), new BigDecimal("6"),
                new BigDecimal("10"), new BigDecimal("7"));
        assertEquals(BigDecimal.ZERO, result);
    }

    @Test
    public void testUnitCostAfterOutbound_keepsWhenRemaining() {
        assertEquals(new BigDecimal("5"),
                ErpStockCostCalculator.unitCostAfterOutbound(
                        new BigDecimal("10"), new BigDecimal("5"), new BigDecimal("4")));
    }

    @Test
    public void testUnitCostAfterOutbound_clearsWhenEmpty() {
        assertEquals(BigDecimal.ZERO,
                ErpStockCostCalculator.unitCostAfterOutbound(
                        new BigDecimal("10"), new BigDecimal("5"), new BigDecimal("10")));
    }

    @Test
    public void testCostAmount_scale6() {
        assertEquals(new BigDecimal("15.000000"),
                ErpStockCostCalculator.costAmount(new BigDecimal("3"), new BigDecimal("5")));
    }

}
