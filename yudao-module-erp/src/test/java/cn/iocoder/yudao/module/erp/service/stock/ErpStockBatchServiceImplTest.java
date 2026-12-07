package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockBatchDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockBatchMapper;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockBatchAllocation;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_BATCH_NOT_ENOUGH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ErpStockBatchServiceImpl} 单元测试
 */
public class ErpStockBatchServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpStockBatchServiceImpl stockBatchService;

    @Mock
    private ErpStockBatchMapper stockBatchMapper;

    @Test
    public void testIncreaseOnInbound_skipWhenNoBatchNo() {
        List<ErpStockBatchAllocation> allocations = stockBatchService.increaseOnInbound(
                100L, 2L, new BigDecimal("3"), null);
        assertTrue(allocations.isEmpty());
        verify(stockBatchMapper, never()).insert(any(ErpStockBatchDO.class));
    }

    @Test
    public void testDecreaseOnOutbound_fifoDeductsEarlierBatchFirst() {
        ErpStockBatchDO first = new ErpStockBatchDO().setId(1L).setBatchNo("A")
                .setCount(new BigDecimal("2"));
        ErpStockBatchDO second = new ErpStockBatchDO().setId(2L).setBatchNo("B")
                .setCount(new BigDecimal("5"));
        when(stockBatchMapper.selectListInStockFifo(100L, 2L)).thenReturn(List.of(first, second));
        when(stockBatchMapper.decreaseCount(1L, new BigDecimal("2"))).thenReturn(1);
        when(stockBatchMapper.decreaseCount(2L, new BigDecimal("1"))).thenReturn(1);

        List<ErpStockBatchAllocation> allocations = stockBatchService.decreaseOnOutbound(
                100L, 2L, new BigDecimal("3"), null);

        assertEquals(2, allocations.size());
        assertEquals("A", allocations.get(0).getBatchNo());
        assertEquals(new BigDecimal("2"), allocations.get(0).getCount());
        assertEquals("B", allocations.get(1).getBatchNo());
        assertEquals(new BigDecimal("1"), allocations.get(1).getCount());
        verify(stockBatchMapper).decreaseCount(1L, new BigDecimal("2"));
        verify(stockBatchMapper).decreaseCount(2L, new BigDecimal("1"));
    }

    @Test
    public void testDecreaseOnOutbound_specifiedNotEnough() {
        when(stockBatchMapper.selectByProductWarehouseBatch(100L, 2L, "A"))
                .thenReturn(new ErpStockBatchDO().setId(1L).setBatchNo("A").setCount(new BigDecimal("1")));
        when(stockBatchMapper.decreaseCount(1L, new BigDecimal("3"))).thenReturn(0);

        assertServiceException(() -> stockBatchService.decreaseOnOutbound(100L, 2L, new BigDecimal("3"), "A"),
                STOCK_BATCH_NOT_ENOUGH, 100L, 2L);
    }

    @Test
    public void testDecreaseOnOutbound_skipWhenNoBatches() {
        when(stockBatchMapper.selectListInStockFifo(100L, 2L)).thenReturn(List.of());

        List<ErpStockBatchAllocation> allocations = stockBatchService.decreaseOnOutbound(
                100L, 2L, new BigDecimal("3"), null);
        assertTrue(allocations.isEmpty());
        verify(stockBatchMapper, never()).decreaseCount(any(), any());
    }

}
