package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockMapper;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockCostSnapshot;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_COUNT_CONCURRENT;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_COUNT_NEGATIVE;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_COUNT_NEGATIVE2;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_IN_TRANSIT_NOT_ENOUGH;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_RESERVED_NOT_ENOUGH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 库存三量：现存量 / 预占 / 在途。可用量 = count - reserved_count，不落库。
 *
 * 并发闸门在 Mapper 条件更新：行数为 0 时抛库存不足类异常。
 */
public class ErpStockServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpStockServiceImpl stockService;

    @Mock
    private ErpProductService productService;
    @Mock
    private ErpWarehouseService warehouseService;
    @Mock
    private ErpStockMapper stockMapper;

    @Test
    public void testIncrease_insertsZeroRowThenAdds() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L)).thenReturn(null);
        when(stockMapper.insert(any(ErpStockDO.class))).thenAnswer(invocation -> {
            ErpStockDO stock = invocation.getArgument(0);
            assertEquals(BigDecimal.ZERO, stock.getCount());
            assertEquals(BigDecimal.ZERO, stock.getReservedCount());
            assertEquals(BigDecimal.ZERO, stock.getInTransitCount());
            assertEquals(BigDecimal.ZERO, stock.getUnitCost());
            stock.setId(9L);
            return 1;
        });
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("5")), eq(false), isNull(),
                eq(BigDecimal.ZERO), eq(BigDecimal.ZERO))).thenReturn(1);

        BigDecimal total = stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("5"));

        assertEquals(new BigDecimal("5"), total);
    }

    @Test
    public void testDecrease_success() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0"));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("-4")), eq(false), eq(BigDecimal.ZERO),
                eq(new BigDecimal("10")), eq(BigDecimal.ZERO))).thenReturn(1);

        BigDecimal total = stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("-4"));

        assertEquals(new BigDecimal("6"), total);
    }

    @Test
    public void testDecrease_belowAvailableThrowsBeforeUpdate() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "7", "0"));
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        // 可用量 3，扣 4 失败，不能击穿预占
        assertServiceException(() -> stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("-4")),
                STOCK_COUNT_NEGATIVE, "螺丝", "主仓", new BigDecimal("3"), new BigDecimal("-4"));
        verify(stockMapper, never()).updateCountIncrement(any(), any(), anyBoolean(), nullable(BigDecimal.class));
    }

    @Test
    public void testDecrease_conditionalUpdateMissIsOversell() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0"));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("-6")), eq(false), eq(BigDecimal.ZERO),
                eq(new BigDecimal("10")), eq(BigDecimal.ZERO))).thenReturn(0);

        assertServiceException(() -> stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("-6")),
                STOCK_COUNT_CONCURRENT);
    }

    @Test
    public void testReserve_success() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0"));
        when(stockMapper.increaseReservedCount(eq(9L), eq(new BigDecimal("4")))).thenReturn(1);

        stockService.reserve(1L, 2L, new BigDecimal("4"));

        verify(stockMapper).increaseReservedCount(9L, new BigDecimal("4"));
        assertEquals(new BigDecimal("10"), stock(9L, "10", "0", "0").getAvailable());
        assertEquals(new BigDecimal("6"), stock(9L, "10", "4", "0").getAvailable());
    }

    @Test
    public void testReserve_availableNotEnough() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "8", "0"));
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.reserve(1L, 2L, new BigDecimal("3")),
                STOCK_COUNT_NEGATIVE, "螺丝", "主仓", new BigDecimal("2"), new BigDecimal("3"));
        verify(stockMapper, never()).increaseReservedCount(any(), any());
    }

    @Test
    public void testReserve_conditionalUpdateMiss() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0"));
        when(stockMapper.increaseReservedCount(eq(9L), eq(new BigDecimal("6")))).thenReturn(0);
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.reserve(1L, 2L, new BigDecimal("6")),
                STOCK_COUNT_NEGATIVE2, "螺丝", "主仓");
    }

    @Test
    public void testShipFromReserved_success() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "6", "0", "5"));
        when(stockMapper.updateShipFromReserved(eq(9L), eq(new BigDecimal("4")), eq(false), eq(new BigDecimal("5"))))
                .thenReturn(1);

        ErpStockCostSnapshot snapshot = stockService.shipFromReserved(1L, 2L, new BigDecimal("4"));

        verify(stockMapper).updateShipFromReserved(9L, new BigDecimal("4"), false, new BigDecimal("5"));
        assertEquals(new BigDecimal("5"), snapshot.getCostPrice());
        assertEquals(new BigDecimal("20.000000"), snapshot.getCostAmount());
        assertEquals(new BigDecimal("5"), snapshot.getUnitCostAfter());
    }

    @Test
    public void testShipFromReserved_reservedNotEnough() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "2", "0"));
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.shipFromReserved(1L, 2L, new BigDecimal("4")),
                STOCK_RESERVED_NOT_ENOUGH, "螺丝", "主仓");
        verify(stockMapper, never()).updateShipFromReserved(any(), any(), anyBoolean(), nullable(BigDecimal.class));
    }

    @Test
    public void testShipFromReserved_conditionalUpdateMiss() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "6", "0"));
        when(stockMapper.updateShipFromReserved(eq(9L), eq(new BigDecimal("4")), eq(false), eq(BigDecimal.ZERO))).thenReturn(0);
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.shipFromReserved(1L, 2L, new BigDecimal("4")),
                STOCK_RESERVED_NOT_ENOUGH, "螺丝", "主仓");
    }

    @Test
    public void testReceiveFromInTransit_success() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "1", "0", "5"));
        when(stockMapper.updateReceiveFromInTransit(eq(9L), eq(new BigDecimal("3")), isNull())).thenReturn(1);

        stockService.receiveFromInTransit(1L, 2L, new BigDecimal("3"), null);

        verify(stockMapper).updateReceiveFromInTransit(9L, new BigDecimal("3"), null);
    }

    @Test
    public void testReceiveFromInTransit_weightedAverage() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "10", "5"));
        when(stockMapper.updateReceiveFromInTransit(eq(9L), eq(new BigDecimal("10")), eq(new BigDecimal("6.000000"))))
                .thenReturn(1);

        ErpStockCostSnapshot snapshot = stockService.receiveFromInTransit(
                1L, 2L, new BigDecimal("10"), new BigDecimal("7"));

        verify(stockMapper).updateReceiveFromInTransit(9L, new BigDecimal("10"), new BigDecimal("6.000000"));
        assertEquals(new BigDecimal("7"), snapshot.getCostPrice());
        assertEquals(new BigDecimal("70.000000"), snapshot.getCostAmount());
        assertEquals(new BigDecimal("6.000000"), snapshot.getUnitCostAfter());
    }

    @Test
    public void testApplyCountChange_inboundWeighted() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0", "5"));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("10")), eq(false), eq(new BigDecimal("6.000000")),
                eq(new BigDecimal("10")), eq(new BigDecimal("5"))))
                .thenReturn(1);

        ErpStockCostSnapshot snapshot = stockService.applyCountChange(
                1L, 2L, new BigDecimal("10"), new BigDecimal("7"));

        assertEquals(new BigDecimal("6.000000"), snapshot.getUnitCostAfter());
        assertEquals(new BigDecimal("20"), snapshot.getCountAfter());
    }

    @Test
    public void testApplyCountChange_outboundKeepsUnitCost() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0", "5"));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("-4")), eq(false), eq(new BigDecimal("5")),
                eq(new BigDecimal("10")), eq(new BigDecimal("5"))))
                .thenReturn(1);

        ErpStockCostSnapshot snapshot = stockService.applyCountChange(1L, 2L, new BigDecimal("-4"), null);

        assertEquals(new BigDecimal("5"), snapshot.getCostPrice());
        assertEquals(new BigDecimal("5"), snapshot.getUnitCostAfter());
        assertEquals(new BigDecimal("20.000000"), snapshot.getCostAmount());
    }

    @Test
    public void testApplyCountChange_outboundClearsWhenEmpty() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0", "5"));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("-10")), eq(false), eq(BigDecimal.ZERO),
                eq(new BigDecimal("10")), eq(new BigDecimal("5"))))
                .thenReturn(1);

        ErpStockCostSnapshot snapshot = stockService.applyCountChange(1L, 2L, new BigDecimal("-10"), null);

        assertEquals(BigDecimal.ZERO, snapshot.getUnitCostAfter());
        assertEquals(BigDecimal.ZERO, snapshot.getCountAfter());
    }

    @Test
    public void testUnshipToReserved_restoresUnitCostWhenSoldOut() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "0", "0", "0", "0"));
        when(stockMapper.updateUnshipToReserved(eq(9L), eq(new BigDecimal("4")), eq(new BigDecimal("5"))))
                .thenReturn(1);

        ErpStockCostSnapshot snapshot = stockService.unshipToReserved(
                1L, 2L, new BigDecimal("4"), new BigDecimal("5"));

        verify(stockMapper).updateUnshipToReserved(9L, new BigDecimal("4"), new BigDecimal("5"));
        assertEquals(new BigDecimal("5"), snapshot.getUnitCostAfter());
    }

    @Test
    public void testUnreceiveToInTransit_reverseWeighted() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "20", "0", "0", "6"));
        when(stockMapper.updateUnreceiveToInTransit(eq(9L), eq(new BigDecimal("10")), eq(false), eq(new BigDecimal("5.000000"))))
                .thenReturn(1);

        ErpStockCostSnapshot snapshot = stockService.unreceiveToInTransit(
                1L, 2L, new BigDecimal("10"), new BigDecimal("7"));

        verify(stockMapper).updateUnreceiveToInTransit(9L, new BigDecimal("10"), false, new BigDecimal("5.000000"));
        assertEquals(new BigDecimal("5.000000"), snapshot.getUnitCostAfter());
        assertEquals(new BigDecimal("10"), snapshot.getCountAfter());
    }

    @Test
    public void testReceiveFromInTransit_inTransitNotEnough() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "1", "0", "2"));
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.receiveFromInTransit(1L, 2L, new BigDecimal("3"), new BigDecimal("7")),
                STOCK_IN_TRANSIT_NOT_ENOUGH, "螺丝", "主仓");
        verify(stockMapper, never()).updateReceiveFromInTransit(any(), any(), nullable(BigDecimal.class));
    }

    @Test
    public void testReceiveFromInTransit_conditionalUpdateMiss() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "1", "0", "5"));
        when(stockMapper.updateReceiveFromInTransit(eq(9L), eq(new BigDecimal("3")), isNull())).thenReturn(0);
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.receiveFromInTransit(1L, 2L, new BigDecimal("3"), null),
                STOCK_IN_TRANSIT_NOT_ENOUGH, "螺丝", "主仓");
    }

    private static ErpStockDO stock(Long id, String count, String reserved, String inTransit) {
        return stock(id, count, reserved, inTransit, "0");
    }

    private static ErpStockDO stock(Long id, String count, String reserved, String inTransit, String unitCost) {
        return new ErpStockDO().setId(id).setProductId(1L).setWarehouseId(2L)
                .setCount(new BigDecimal(count))
                .setReservedCount(new BigDecimal(reserved))
                .setInTransitCount(new BigDecimal(inTransit))
                .setUnitCost(new BigDecimal(unitCost));
    }

}
