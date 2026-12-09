package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpSerialNumberDO;
import cn.iocoder.yudao.module.erp.dal.mysql.product.ErpProductMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpSerialNumberMapper;
import cn.iocoder.yudao.module.erp.enums.stock.ErpSerialStatusEnum;
import cn.iocoder.yudao.module.erp.enums.stock.ErpStockRecordBizTypeEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SERIAL_NUMBER_COUNT_NOT_INTEGER;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SERIAL_NUMBER_COUNT_NOT_MATCH;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SERIAL_NUMBER_DUPLICATE;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SERIAL_NUMBER_NOT_IN_STOCK;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SERIAL_NUMBER_NOT_SOLD;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SERIAL_NUMBER_REQUIRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ErpSerialNumberServiceImpl} 单元测试：出库绑定 IN_STOCK → SOLD。
 */
public class ErpSerialNumberServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpSerialNumberServiceImpl serialNumberService;

    @Mock
    private ErpSerialNumberMapper serialNumberMapper;
    @Mock
    private ErpProductMapper productMapper;

    @Test
    public void testInbound_createsInStock() {
        when(serialNumberMapper.selectByProductIdAndSerialNo(100L, "SN1")).thenReturn(null);

        serialNumberService.inbound(100L, 2L, "B1", "SN1", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.PURCHASE_IN.getType(), 8L, 81L);

        ArgumentCaptor<ErpSerialNumberDO> captor = ArgumentCaptor.forClass(ErpSerialNumberDO.class);
        verify(serialNumberMapper).insert(captor.capture());
        assertEquals("SN1", captor.getValue().getSerialNo());
        assertEquals(ErpSerialStatusEnum.IN_STOCK.getStatus(), captor.getValue().getStatus());
    }

    @Test
    public void testInbound_duplicate() {
        when(serialNumberMapper.selectByProductIdAndSerialNo(100L, "SN1"))
                .thenReturn(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1"));

        assertServiceException(() -> serialNumberService.inbound(100L, 2L, null, "SN1", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.PURCHASE_IN.getType(), 8L, 81L), SERIAL_NUMBER_DUPLICATE, "SN1");
        verify(serialNumberMapper, never()).insert(any(ErpSerialNumberDO.class));
    }

    @Test
    public void testOutbound_soldThenUnOutboundCanSellAgain() {
        when(serialNumberMapper.selectByProductIdAndSerialNo(100L, "SN1"))
                .thenReturn(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1")
                        .setWarehouseId(2L).setStatus(ErpSerialStatusEnum.IN_STOCK.getStatus()));

        serialNumberService.outbound(100L, 2L, "SN1", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.SALE_OUT.getType(), 9L, 91L);

        ArgumentCaptor<ErpSerialNumberDO> soldCaptor = ArgumentCaptor.forClass(ErpSerialNumberDO.class);
        verify(serialNumberMapper).updateById(soldCaptor.capture());
        assertEquals(ErpSerialStatusEnum.SOLD.getStatus(), soldCaptor.getValue().getStatus());

        when(serialNumberMapper.selectListByBiz(ErpStockRecordBizTypeEnum.SALE_OUT.getType(), 9L))
                .thenReturn(List.of(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1")
                        .setStatus(ErpSerialStatusEnum.SOLD.getStatus())));
        serialNumberService.unOutbound(ErpStockRecordBizTypeEnum.SALE_OUT.getType(), 9L);

        ArgumentCaptor<ErpSerialNumberDO> restoreCaptor = ArgumentCaptor.forClass(ErpSerialNumberDO.class);
        verify(serialNumberMapper, org.mockito.Mockito.times(2)).updateById(restoreCaptor.capture());
        assertEquals(ErpSerialStatusEnum.IN_STOCK.getStatus(), restoreCaptor.getAllValues().get(1).getStatus());
    }

    @Test
    public void testOutbound_notInStock() {
        when(serialNumberMapper.selectByProductIdAndSerialNo(100L, "SN1"))
                .thenReturn(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1")
                        .setStatus(ErpSerialStatusEnum.SOLD.getStatus()));

        assertServiceException(() -> serialNumberService.outbound(100L, 2L, "SN1", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.SALE_OUT.getType(), 9L, 91L), SERIAL_NUMBER_NOT_IN_STOCK, "SN1");
    }

    @Test
    public void testInbound_serialRequiredMissing() {
        when(productMapper.selectById(100L)).thenReturn(new ErpProductDO().setId(100L)
                .setName("联想笔记本").setSerialEnabled(true));

        assertServiceException(() -> serialNumberService.inbound(100L, 2L, "B1", null, BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.PURCHASE_IN.getType(), 8L, 81L),
                SERIAL_NUMBER_REQUIRED, "联想笔记本");
        verify(serialNumberMapper, never()).insert(any(ErpSerialNumberDO.class));
    }

    @Test
    public void testInbound_serialRequiredCountNotInteger() {
        when(productMapper.selectById(100L)).thenReturn(new ErpProductDO().setId(100L)
                .setName("联想笔记本").setSerialEnabled(true));

        assertServiceException(() -> serialNumberService.inbound(100L, 2L, "B1", "SN1", new BigDecimal("1.5"),
                ErpStockRecordBizTypeEnum.PURCHASE_IN.getType(), 8L, 81L),
                SERIAL_NUMBER_COUNT_NOT_INTEGER, "联想笔记本");
        verify(serialNumberMapper, never()).insert(any(ErpSerialNumberDO.class));
    }

    @Test
    public void testOutbound_serialRequiredMissing() {
        when(productMapper.selectById(100L)).thenReturn(new ErpProductDO().setId(100L)
                .setName("联想笔记本").setSerialEnabled(true));

        assertServiceException(() -> serialNumberService.outbound(100L, 2L, "", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.SALE_OUT.getType(), 9L, 91L),
                SERIAL_NUMBER_REQUIRED, "联想笔记本");
    }

    @Test
    public void testSaleReturn_restoresInStockThenUnapproveSellsAgain() {
        when(serialNumberMapper.selectByProductIdAndSerialNo(100L, "SN1"))
                .thenReturn(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1")
                        .setWarehouseId(9L).setStatus(ErpSerialStatusEnum.SOLD.getStatus()));

        serialNumberService.saleReturn(100L, 2L, "SN1", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.SALE_RETURN.getType(), 7L, 71L);

        ArgumentCaptor<ErpSerialNumberDO> restoreCaptor = ArgumentCaptor.forClass(ErpSerialNumberDO.class);
        verify(serialNumberMapper).updateById(restoreCaptor.capture());
        assertEquals(ErpSerialStatusEnum.IN_STOCK.getStatus(), restoreCaptor.getValue().getStatus());
        assertEquals(2L, restoreCaptor.getValue().getWarehouseId());

        when(serialNumberMapper.selectListByBiz(ErpStockRecordBizTypeEnum.SALE_RETURN.getType(), 7L))
                .thenReturn(List.of(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1")
                        .setStatus(ErpSerialStatusEnum.IN_STOCK.getStatus())));
        serialNumberService.unSaleReturn(ErpStockRecordBizTypeEnum.SALE_RETURN.getType(), 7L);

        ArgumentCaptor<ErpSerialNumberDO> soldCaptor = ArgumentCaptor.forClass(ErpSerialNumberDO.class);
        verify(serialNumberMapper, org.mockito.Mockito.times(2)).updateById(soldCaptor.capture());
        assertEquals(ErpSerialStatusEnum.SOLD.getStatus(), soldCaptor.getAllValues().get(1).getStatus());
    }

    @Test
    public void testSaleReturn_notSold() {
        when(serialNumberMapper.selectByProductIdAndSerialNo(100L, "SN1"))
                .thenReturn(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1")
                        .setStatus(ErpSerialStatusEnum.IN_STOCK.getStatus()));

        assertServiceException(() -> serialNumberService.saleReturn(100L, 2L, "SN1", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.SALE_RETURN.getType(), 7L, 71L), SERIAL_NUMBER_NOT_SOLD, "SN1");
    }

    @Test
    public void testSaleReturn_countNotMatch() {
        assertServiceException(() -> serialNumberService.saleReturn(100L, 2L, "SN1,SN2", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.SALE_RETURN.getType(), 7L, 71L),
                SERIAL_NUMBER_COUNT_NOT_MATCH, 2, "1");
        verify(serialNumberMapper, never()).updateById(any(ErpSerialNumberDO.class));
    }

    @Test
    public void testPurchaseReturn_marksReturnedThenUnapproveRestores() {
        when(serialNumberMapper.selectByProductIdAndSerialNo(100L, "SN1"))
                .thenReturn(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1")
                        .setWarehouseId(2L).setStatus(ErpSerialStatusEnum.IN_STOCK.getStatus()));

        serialNumberService.purchaseReturn(100L, 2L, "SN1", BigDecimal.ONE,
                ErpStockRecordBizTypeEnum.PURCHASE_RETURN.getType(), 6L, 61L);

        ArgumentCaptor<ErpSerialNumberDO> returnedCaptor = ArgumentCaptor.forClass(ErpSerialNumberDO.class);
        verify(serialNumberMapper).updateById(returnedCaptor.capture());
        assertEquals(ErpSerialStatusEnum.RETURNED.getStatus(), returnedCaptor.getValue().getStatus());

        when(serialNumberMapper.selectListByBiz(ErpStockRecordBizTypeEnum.PURCHASE_RETURN.getType(), 6L))
                .thenReturn(List.of(new ErpSerialNumberDO().setId(1L).setSerialNo("SN1")
                        .setStatus(ErpSerialStatusEnum.RETURNED.getStatus())));
        serialNumberService.unPurchaseReturn(ErpStockRecordBizTypeEnum.PURCHASE_RETURN.getType(), 6L);

        ArgumentCaptor<ErpSerialNumberDO> stockCaptor = ArgumentCaptor.forClass(ErpSerialNumberDO.class);
        verify(serialNumberMapper, org.mockito.Mockito.times(2)).updateById(stockCaptor.capture());
        assertEquals(ErpSerialStatusEnum.IN_STOCK.getStatus(), stockCaptor.getAllValues().get(1).getStatus());
    }

}
