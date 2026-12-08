package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockRecordDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockRecordMapper;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockCostSnapshot;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockRecordCreateReqBO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

/**
 * createStockRecord 必须先更新结存，再 select 现存量写入 totalCount。
 */
public class ErpStockRecordServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpStockRecordServiceImpl stockRecordService;

    @Mock
    private ErpStockRecordMapper stockRecordMapper;
    @Mock
    private ErpStockService stockService;

    @Test
    public void testCreateStockRecord_totalCountIsReSelectedCount() {
        ErpStockRecordCreateReqBO reqBO = new ErpStockRecordCreateReqBO(
                1L, 2L, new BigDecimal("5"), 70, 8L, 81L, "CGRK001");
        when(stockService.applyCountChange(1L, 2L, new BigDecimal("5"), null))
                .thenReturn(new ErpStockCostSnapshot(
                        new BigDecimal("2"), new BigDecimal("10.000000"),
                        new BigDecimal("15"), new BigDecimal("2")));
        when(stockService.getStock(1L, 2L))
                .thenReturn(new ErpStockDO().setCount(new BigDecimal("15")));
        when(stockRecordMapper.insert(any(ErpStockRecordDO.class))).thenReturn(1);

        stockRecordService.createStockRecord(reqBO);

        InOrder inOrder = inOrder(stockService, stockRecordMapper);
        inOrder.verify(stockService).applyCountChange(1L, 2L, new BigDecimal("5"), null);
        inOrder.verify(stockService).getStock(1L, 2L);
        ArgumentCaptor<ErpStockRecordDO> captor = ArgumentCaptor.forClass(ErpStockRecordDO.class);
        inOrder.verify(stockRecordMapper).insert(captor.capture());
        assertEquals(new BigDecimal("15"), captor.getValue().getTotalCount());
        assertEquals(new BigDecimal("2"), captor.getValue().getCostPrice());
        assertEquals(new BigDecimal("10.000000"), captor.getValue().getCostAmount());
    }

}
