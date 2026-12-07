package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockMapper;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_COUNT_NEGATIVE;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_COUNT_NEGATIVE2;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_IN_TRANSIT_NOT_ENOUGH;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_RESERVED_NOT_ENOUGH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
            stock.setId(9L);
            return 1;
        });
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("5")), eq(false))).thenReturn(1);

        BigDecimal total = stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("5"));

        assertEquals(new BigDecimal("5"), total);
    }

    @Test
    public void testDecrease_success() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0"));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("-4")), eq(false))).thenReturn(1);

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
        verify(stockMapper, never()).updateCountIncrement(any(), any(), eq(false));
    }

    @Test
    public void testDecrease_conditionalUpdateMissIsOversell() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "0", "0"));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("-6")), eq(false))).thenReturn(0);
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("-6")),
                STOCK_COUNT_NEGATIVE2, "螺丝", "主仓");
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
                .thenReturn(stock(9L, "10", "6", "0"));
        when(stockMapper.updateShipFromReserved(eq(9L), eq(new BigDecimal("4")), eq(false))).thenReturn(1);

        stockService.shipFromReserved(1L, 2L, new BigDecimal("4"));

        verify(stockMapper).updateShipFromReserved(9L, new BigDecimal("4"), false);
    }

    @Test
    public void testShipFromReserved_reservedNotEnough() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "2", "0"));
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.shipFromReserved(1L, 2L, new BigDecimal("4")),
                STOCK_RESERVED_NOT_ENOUGH, "螺丝", "主仓");
        verify(stockMapper, never()).updateShipFromReserved(any(), any(), eq(false));
    }

    @Test
    public void testShipFromReserved_conditionalUpdateMiss() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "10", "6", "0"));
        when(stockMapper.updateShipFromReserved(eq(9L), eq(new BigDecimal("4")), eq(false))).thenReturn(0);
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.shipFromReserved(1L, 2L, new BigDecimal("4")),
                STOCK_RESERVED_NOT_ENOUGH, "螺丝", "主仓");
    }

    @Test
    public void testReceiveFromInTransit_success() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "1", "0", "5"));
        when(stockMapper.updateReceiveFromInTransit(eq(9L), eq(new BigDecimal("3")))).thenReturn(1);

        stockService.receiveFromInTransit(1L, 2L, new BigDecimal("3"));

        verify(stockMapper).updateReceiveFromInTransit(9L, new BigDecimal("3"));
    }

    @Test
    public void testReceiveFromInTransit_inTransitNotEnough() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "1", "0", "2"));
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.receiveFromInTransit(1L, 2L, new BigDecimal("3")),
                STOCK_IN_TRANSIT_NOT_ENOUGH, "螺丝", "主仓");
        verify(stockMapper, never()).updateReceiveFromInTransit(any(), any());
    }

    @Test
    public void testReceiveFromInTransit_conditionalUpdateMiss() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(stock(9L, "1", "0", "5"));
        when(stockMapper.updateReceiveFromInTransit(eq(9L), eq(new BigDecimal("3")))).thenReturn(0);
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.receiveFromInTransit(1L, 2L, new BigDecimal("3")),
                STOCK_IN_TRANSIT_NOT_ENOUGH, "螺丝", "主仓");
    }

    private static ErpStockDO stock(Long id, String count, String reserved, String inTransit) {
        return new ErpStockDO().setId(id).setProductId(1L).setWarehouseId(2L)
                .setCount(new BigDecimal(count))
                .setReservedCount(new BigDecimal(reserved))
                .setInTransitCount(new BigDecimal(inTransit));
    }

}
