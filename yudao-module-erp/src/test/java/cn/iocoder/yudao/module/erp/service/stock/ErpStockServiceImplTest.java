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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 开箱库存数量规则。锁住 master-jdk17 上的现有语义，不引入预占 / 在途 / 可用。
 *
 * 并发超卖的真正闸门在 {@link ErpStockMapper#updateCountIncrement}：
 * 扣减且不允许负数时，SQL 带 {@code count >= abs(delta)}。更新行数为 0 时，
 * 本服务抛出 {@code STOCK_COUNT_NEGATIVE2}。下面用 mock 把这条失败路径固定下来。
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
                .thenReturn(new ErpStockDO().setId(9L).setProductId(1L).setWarehouseId(2L).setCount(new BigDecimal("10")));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("-4")), eq(false))).thenReturn(1);

        BigDecimal total = stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("-4"));

        assertEquals(new BigDecimal("6"), total);
    }

    @Test
    public void testDecrease_belowBookThrowsBeforeUpdate() {
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(new ErpStockDO().setId(9L).setCount(new BigDecimal("3")));
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("-4")),
                STOCK_COUNT_NEGATIVE, "螺丝", "主仓", new BigDecimal("3"), new BigDecimal("-4"));
        verify(stockMapper, never()).updateCountIncrement(any(), any(), eq(false));
    }

    @Test
    public void testDecrease_conditionalUpdateMissIsOversell() {
        // 内存里看到库存 10，扣 6 能通过 Java 判断；另一笔事务已经把库存扣掉时，条件更新返回 0。
        when(stockMapper.selectByProductIdAndWarehouseId(1L, 2L))
                .thenReturn(new ErpStockDO().setId(9L).setCount(new BigDecimal("10")));
        when(stockMapper.updateCountIncrement(eq(9L), eq(new BigDecimal("-6")), eq(false))).thenReturn(0);
        when(productService.getProduct(1L)).thenReturn(new ErpProductDO().setName("螺丝"));
        when(warehouseService.getWarehouse(2L)).thenReturn(new ErpWarehouseDO().setName("主仓"));

        assertServiceException(() -> stockService.updateStockCountIncrement(1L, 2L, new BigDecimal("-6")),
                STOCK_COUNT_NEGATIVE2, "螺丝", "主仓");
    }

}
