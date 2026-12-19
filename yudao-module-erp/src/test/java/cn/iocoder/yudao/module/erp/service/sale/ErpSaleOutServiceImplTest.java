package cn.iocoder.yudao.module.erp.service.sale;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleReturnDO;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleReturnItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleReturnMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.stock.ErpStockRecordBizTypeEnum;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpBizNoDuplicateService;
import cn.iocoder.yudao.module.erp.service.stock.ErpSerialNumberService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockBatchService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockPeriodCloseService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockRecordService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockService;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockCostSnapshot;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockRecordCreateReqBO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_OUT_FAIL_RECEIPT_PRICE_EXCEED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_OUT_PROCESS_FAIL_EXISTS_RETURN;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_OUT_PROCESS_FAIL_REASON_REQUIRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * {@link ErpSaleOutServiceImpl} 的单元测试类
 *
 * @author 芋道源码
 */
public class ErpSaleOutServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpSaleOutServiceImpl saleOutService;

    @Mock
    private ErpSaleOutMapper saleOutMapper;
    @Mock
    private ErpSaleOutItemMapper saleOutItemMapper;
    @Mock
    private ErpSaleOrderService saleOrderService;
    @Mock
    private ErpProductService productService;
    @Mock
    private ErpStockService stockService;
    @Mock
    private ErpStockRecordService stockRecordService;
    @Mock
    private ErpStockBatchService stockBatchService;
    @Mock
    private ErpSerialNumberService serialNumberService;
    @Mock
    private ErpStockPeriodCloseService periodCloseService;
    @Mock
    private ErpSaleReturnMapper saleReturnMapper;
    @Mock
    private ErpSaleReturnItemMapper saleReturnItemMapper;
    @Mock
    private ErpBizNoDuplicateService bizNoDuplicateService;

    @Test
    public void testUpdateSaleInReceiptPrice_sameValueDifferentScale() {
        // mock 数据
        when(saleOutMapper.selectById(1L)).thenReturn(new ErpSaleOutDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setReceiptPrice(new BigDecimal("1.0")));

        // 调用
        saleOutService.updateSaleInReceiptPrice(1L, new BigDecimal("1.00"));
        // 断言：金额未变化，不更新
        verify(saleOutMapper, never()).updateById(any(ErpSaleOutDO.class));
    }

    @Test
    public void testUpdateSaleInReceiptPrice_changed() {
        // mock 数据
        when(saleOutMapper.selectById(1L)).thenReturn(new ErpSaleOutDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setReceiptPrice(new BigDecimal("1.0")));

        // 调用
        saleOutService.updateSaleInReceiptPrice(1L, new BigDecimal("2"));
        // 断言
        ArgumentCaptor<ErpSaleOutDO> captor = ArgumentCaptor.forClass(ErpSaleOutDO.class);
        verify(saleOutMapper).updateById(captor.capture());
        assertEquals(1L, captor.getValue().getId());
        assertEquals(new BigDecimal("2"), captor.getValue().getReceiptPrice());
    }

    @Test
    public void testUpdateSaleInReceiptPrice_exceed() {
        // mock 数据
        when(saleOutMapper.selectById(1L)).thenReturn(new ErpSaleOutDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setReceiptPrice(new BigDecimal("1.0")));

        // 调用，并断言
        assertServiceException(() -> saleOutService.updateSaleInReceiptPrice(1L, new BigDecimal("10.01")),
                SALE_OUT_FAIL_RECEIPT_PRICE_EXCEED, new BigDecimal("10.01"), new BigDecimal("10.00"));
        verify(saleOutMapper, never()).updateById(any(ErpSaleOutDO.class));
    }

    @Test
    public void testUpdateSaleOutStatus_approveShipsFromReserved() {
        mockSaleOutStatusChange(ErpAuditStatus.PROCESS.getStatus());

        saleOutService.updateSaleOutStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(stockService).shipFromReserved(100L, 2L, new BigDecimal("3"));
        ArgumentCaptor<ErpStockRecordCreateReqBO> captor = ArgumentCaptor.forClass(ErpStockRecordCreateReqBO.class);
        verify(stockRecordService).createStockRecordAfterStockUpdated(captor.capture());
        assertEquals(ErpStockRecordBizTypeEnum.SALE_OUT.getType(), captor.getValue().getBizType());
        assertEquals(new BigDecimal("-3"), captor.getValue().getCount());
        assertEquals(new BigDecimal("5"), captor.getValue().getCostPrice());
        assertEquals(new BigDecimal("15.000000"), captor.getValue().getCostAmount());
        verify(saleOrderService).updateSaleOrderOutCount(eq(9L), any());
        verify(stockBatchService, never()).decreaseOnOutbound(any(), any(), any(), any());
        verify(serialNumberService, never()).outbound(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    public void testUpdateSaleOutStatus_processUnshipsToReserved() {
        mockSaleOutStatusChange(ErpAuditStatus.APPROVE.getStatus());

        saleOutService.updateSaleOutStatus(1L, ErpAuditStatus.PROCESS.getStatus(), "测试反审");

        verify(stockService).unshipToReserved(100L, 2L, new BigDecimal("3"), new BigDecimal("5"));
        ArgumentCaptor<ErpStockRecordCreateReqBO> captor = ArgumentCaptor.forClass(ErpStockRecordCreateReqBO.class);
        verify(stockRecordService).createStockRecordAfterStockUpdated(captor.capture());
        assertEquals(ErpStockRecordBizTypeEnum.SALE_OUT_CANCEL.getType(), captor.getValue().getBizType());
        assertEquals(new BigDecimal("3"), captor.getValue().getCount());
    }

    @Test
    public void testUpdateSaleOrderOutCount_unapprovedOutsAreNotCounted() {
        when(saleOutMapper.selectById(1L)).thenReturn(new ErpSaleOutDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus()).setOrderId(9L).setNo("CK001")
                .setReceiptPrice(BigDecimal.ZERO));
        when(saleOutMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);
        when(saleOutItemMapper.selectListByOutId(1L)).thenReturn(List.of(
                new ErpSaleOutItemDO().setId(11L).setOutId(1L).setProductId(100L)
                        .setWarehouseId(2L).setCount(new BigDecimal("3"))));
        when(stockService.shipFromReserved(any(), any(), any()))
                .thenReturn(new ErpStockCostSnapshot(
                        new BigDecimal("5"), new BigDecimal("15.000000"),
                        new BigDecimal("7"), new BigDecimal("5")));
        when(saleOutMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(Collections.emptyList());
        when(saleOutMapper.selectListByOrderId(9L)).thenReturn(List.of(new ErpSaleOutDO().setId(1L)));
        when(saleOutItemMapper.selectOrderItemCountSumMapByOutIds(Collections.emptyList()))
                .thenReturn(Collections.emptyMap());
        when(saleOutItemMapper.selectOrderItemCountSumMapByOutIds(List.of(1L)))
                .thenReturn(Map.of(10L, new BigDecimal("3")));
        when(saleOrderService.getSaleOrderItemListByOrderId(9L)).thenReturn(Collections.emptyList());

        saleOutService.updateSaleOutStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(saleOrderService).updateSaleOrderOutCount(9L, Collections.emptyMap());
    }

    @Test
    public void testUpdateSaleOutStatus_processWithoutReason() {
        when(saleOutMapper.selectById(1L)).thenReturn(new ErpSaleOutDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus()).setOrderId(9L).setNo("CK001")
                .setReceiptPrice(BigDecimal.ZERO));

        assertServiceException(() -> saleOutService.updateSaleOutStatus(1L, ErpAuditStatus.PROCESS.getStatus()),
                SALE_OUT_PROCESS_FAIL_REASON_REQUIRED);
        verify(stockService, never()).unshipToReserved(any(), any(), any(), any());
    }

    @Test
    public void testUpdateSaleOutStatus_processBlockedByApprovedReturn() {
        when(saleOutMapper.selectById(1L)).thenReturn(new ErpSaleOutDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus()).setOrderId(9L).setNo("CK001")
                .setReceiptPrice(BigDecimal.ZERO));
        when(saleReturnMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(List.of(new ErpSaleReturnDO().setId(40L)));
        when(saleReturnItemMapper.selectOrderItemCountSumMapByReturnIds(List.of(40L)))
                .thenReturn(Map.of(10L, new BigDecimal("3")));
        when(saleOutMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(List.of(new ErpSaleOutDO().setId(1L)));
        when(saleOutItemMapper.selectOrderItemCountSumMapByOutIds(Collections.emptyList()))
                .thenReturn(Collections.emptyMap());
        when(saleOrderService.getSaleOrderItemListByOrderId(9L)).thenReturn(List.of(
                new ErpSaleOrderItemDO().setId(10L).setProductId(100L)));
        when(productService.getProduct(100L)).thenReturn(new ErpProductDO().setId(100L).setName("八宝粥"));

        assertServiceException(
                () -> saleOutService.updateSaleOutStatus(1L, ErpAuditStatus.PROCESS.getStatus(), "反审"),
                SALE_OUT_PROCESS_FAIL_EXISTS_RETURN, "八宝粥", BigDecimal.ZERO);
        verify(saleOutMapper, never()).updateByIdAndStatus(any(), any(), any());
    }

    private void mockSaleOutStatusChange(Integer currentStatus) {
        when(saleOutMapper.selectById(1L)).thenReturn(new ErpSaleOutDO().setId(1L)
                .setStatus(currentStatus).setOrderId(9L).setNo("CK001")
                .setReceiptPrice(BigDecimal.ZERO));
        when(saleOutMapper.updateByIdAndStatus(eq(1L), eq(currentStatus), any())).thenReturn(1);
        when(saleOutItemMapper.selectListByOutId(1L)).thenReturn(List.of(
                new ErpSaleOutItemDO().setId(11L).setOutId(1L).setProductId(100L)
                        .setWarehouseId(2L).setCount(new BigDecimal("3"))
                        .setCostPrice(new BigDecimal("5"))
                        .setCostAmount(new BigDecimal("15.000000"))));
        lenient().when(stockService.shipFromReserved(any(), any(), any()))
                .thenReturn(new ErpStockCostSnapshot(
                        new BigDecimal("5"), new BigDecimal("15.000000"),
                        new BigDecimal("7"), new BigDecimal("5")));
        lenient().when(stockService.unshipToReserved(any(), any(), any(), any()))
                .thenReturn(new ErpStockCostSnapshot(
                        new BigDecimal("5"), new BigDecimal("15.000000"),
                        new BigDecimal("10"), new BigDecimal("5")));
        when(saleOutMapper.selectListByOrderIdAndStatus(eq(9L), any()))
                .thenReturn(Collections.emptyList());
        when(saleOutMapper.selectListByOrderId(9L)).thenReturn(Collections.emptyList());
        lenient().when(saleReturnMapper.selectListByOrderIdAndStatus(eq(9L), any()))
                .thenReturn(Collections.emptyList());
        when(saleOutItemMapper.selectOrderItemCountSumMapByOutIds(any()))
                .thenReturn(Collections.emptyMap());
        when(saleOrderService.getSaleOrderItemListByOrderId(9L)).thenReturn(Collections.emptyList());
    }

}
