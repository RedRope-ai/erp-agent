package cn.iocoder.yudao.module.erp.service.purchase;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.product.ErpProductRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnMapper;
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
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.BATCH_NO_REQUIRED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_IN_ALLOCATE_FAIL_ZERO_COUNT;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_IN_PROCESS_FAIL_ALREADY_SOLD;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_IN_PROCESS_FAIL_REASON_REQUIRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ErpPurchaseInServiceImpl} 的单元测试类
 */
public class ErpPurchaseInServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpPurchaseInServiceImpl purchaseInService;

    @Mock
    private ErpPurchaseInMapper purchaseInMapper;
    @Mock
    private ErpPurchaseInItemMapper purchaseInItemMapper;
    @Mock
    private ErpPurchaseOrderService purchaseOrderService;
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
    private ErpPurchaseReturnMapper purchaseReturnMapper;
    @Mock
    private ErpPurchaseReturnItemMapper purchaseReturnItemMapper;
    @Mock
    private ErpBizNoDuplicateService bizNoDuplicateService;

    @Test
    public void testUpdatePurchaseInStatus_approveReceivesFromInTransit() {
        mockPurchaseInStatusChange(ErpAuditStatus.PROCESS.getStatus());

        purchaseInService.updatePurchaseInStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(stockService).receiveFromInTransit(100L, 2L, new BigDecimal("3"), new BigDecimal("8.000000"));
        ArgumentCaptor<ErpStockRecordCreateReqBO> captor = ArgumentCaptor.forClass(ErpStockRecordCreateReqBO.class);
        verify(stockRecordService).createStockRecordAfterStockUpdated(captor.capture());
        assertEquals(ErpStockRecordBizTypeEnum.PURCHASE_IN.getType(), captor.getValue().getBizType());
        assertEquals(new BigDecimal("3"), captor.getValue().getCount());
        assertEquals(new BigDecimal("8"), captor.getValue().getCostPrice());
        assertEquals(new BigDecimal("24.000000"), captor.getValue().getCostAmount());
        verify(purchaseOrderService).updatePurchaseOrderInCount(eq(9L), any());
    }

    @Test
    public void testUpdatePurchaseInStatus_processUnreceivesToInTransit() {
        mockPurchaseInStatusChange(ErpAuditStatus.APPROVE.getStatus());

        purchaseInService.updatePurchaseInStatus(1L, ErpAuditStatus.PROCESS.getStatus(), "测试反审");

        verify(stockService).unreceiveToInTransit(100L, 2L, new BigDecimal("3"), new BigDecimal("8"));
        ArgumentCaptor<ErpStockRecordCreateReqBO> captor = ArgumentCaptor.forClass(ErpStockRecordCreateReqBO.class);
        verify(stockRecordService).createStockRecordAfterStockUpdated(captor.capture());
        assertEquals(ErpStockRecordBizTypeEnum.PURCHASE_IN_CANCEL.getType(), captor.getValue().getBizType());
        assertEquals(new BigDecimal("-3"), captor.getValue().getCount());
    }

    @Test
    public void testUpdatePurchaseInStatus_approveBatchRequired() {
        when(purchaseInMapper.selectById(1L)).thenReturn(new ErpPurchaseInDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus()).setOrderId(9L).setNo("CGRK001")
                .setPaymentPrice(BigDecimal.ZERO));
        when(purchaseInMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any())).thenReturn(1);
        when(purchaseInItemMapper.selectListByInId(1L)).thenReturn(List.of(
                new ErpPurchaseInItemDO().setId(11L).setInId(1L).setProductId(100L)
                        .setWarehouseId(2L).setCount(new BigDecimal("3"))));
        when(purchaseOrderService.getPurchaseOrderItemListByOrderId(9L)).thenReturn(Collections.emptyList());
        when(productService.getProductVOMap(any())).thenReturn(Map.of(100L,
                new ErpProductRespVO().setId(100L).setName("农夫山泉").setBatchEnabled(true)));

        assertServiceException(() -> purchaseInService.updatePurchaseInStatus(1L, ErpAuditStatus.APPROVE.getStatus()),
                BATCH_NO_REQUIRED, "农夫山泉");
        verify(stockBatchService, never()).increaseOnInbound(any(), any(), any(), any());
    }

    @Test
    public void testUpdatePurchaseInStatus_approveAllocatesOtherPrice() {
        mockPurchaseInStatusChange(ErpAuditStatus.PROCESS.getStatus());
        when(purchaseInMapper.selectById(1L)).thenReturn(new ErpPurchaseInDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus()).setOrderId(9L).setNo("CGRK001")
                .setPaymentPrice(BigDecimal.ZERO).setOtherPrice(new BigDecimal("6")));
        when(purchaseInItemMapper.selectListByInId(1L)).thenReturn(List.of(
                new ErpPurchaseInItemDO().setId(11L).setInId(1L).setProductId(100L)
                        .setWarehouseId(2L).setCount(new BigDecimal("3"))
                        .setProductPrice(new BigDecimal("8"))));
        when(stockService.receiveFromInTransit(eq(100L), eq(2L), eq(new BigDecimal("3")),
                eq(new BigDecimal("10.000000")))).thenReturn(new ErpStockCostSnapshot(
                new BigDecimal("10.000000"), new BigDecimal("30.000000"),
                new BigDecimal("13"), new BigDecimal("10.000000")));

        purchaseInService.updatePurchaseInStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(stockService).receiveFromInTransit(100L, 2L, new BigDecimal("3"),
                new BigDecimal("10.000000"));
    }

    @Test
    public void testUpdatePurchaseInStatus_approveZeroCountCannotAllocate() {
        when(purchaseInMapper.selectById(1L)).thenReturn(new ErpPurchaseInDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus()).setOrderId(9L).setNo("CGRK001")
                .setPaymentPrice(BigDecimal.ZERO).setOtherPrice(new BigDecimal("8")));
        when(purchaseInMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);
        when(purchaseInItemMapper.selectListByInId(1L)).thenReturn(List.of(
                new ErpPurchaseInItemDO().setId(11L).setInId(1L).setProductId(100L)
                        .setWarehouseId(2L).setCount(BigDecimal.ZERO)
                        .setProductPrice(new BigDecimal("8"))));

        assertServiceException(() -> purchaseInService.updatePurchaseInStatus(1L, ErpAuditStatus.APPROVE.getStatus()),
                PURCHASE_IN_ALLOCATE_FAIL_ZERO_COUNT);
        verify(stockService, never()).receiveFromInTransit(any(), any(), any(), any());
    }

    @Test
    public void testUpdatePurchaseInStatus_processAlreadySold() {
        when(purchaseInMapper.selectById(1L)).thenReturn(new ErpPurchaseInDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus()).setOrderId(9L).setNo("CGRK001")
                .setPaymentPrice(BigDecimal.ZERO));
        when(purchaseInItemMapper.selectListByInId(1L)).thenReturn(List.of(
                new ErpPurchaseInItemDO().setId(11L).setInId(1L).setProductId(100L)
                        .setWarehouseId(2L).setCount(new BigDecimal("3"))
                        .setProductPrice(new BigDecimal("8"))));
        when(stockService.getStock(100L, 2L)).thenReturn(
                new ErpStockDO().setCount(BigDecimal.ZERO).setReservedCount(BigDecimal.ZERO));
        when(purchaseReturnMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(Collections.emptyList());

        assertServiceException(() -> purchaseInService.updatePurchaseInStatus(1L, ErpAuditStatus.PROCESS.getStatus(), "货已卖光"),
                PURCHASE_IN_PROCESS_FAIL_ALREADY_SOLD);
        verify(purchaseInMapper, never()).updateByIdAndStatus(any(), any(), any());
        verify(stockService, never()).unreceiveToInTransit(any(), any(), any(), any());
    }

    @Test
    public void testUpdatePurchaseInStatus_processWithoutReason() {
        when(purchaseInMapper.selectById(1L)).thenReturn(new ErpPurchaseInDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus()).setOrderId(9L).setNo("CGRK001")
                .setPaymentPrice(BigDecimal.ZERO));

        assertServiceException(() -> purchaseInService.updatePurchaseInStatus(1L, ErpAuditStatus.PROCESS.getStatus()),
                PURCHASE_IN_PROCESS_FAIL_REASON_REQUIRED);
        verify(stockService, never()).unreceiveToInTransit(any(), any(), any(), any());
    }

    private void mockPurchaseInStatusChange(Integer currentStatus) {
        when(purchaseInMapper.selectById(1L)).thenReturn(new ErpPurchaseInDO().setId(1L)
                .setStatus(currentStatus).setOrderId(9L).setNo("CGRK001")
                .setPaymentPrice(BigDecimal.ZERO));
        when(purchaseInMapper.updateByIdAndStatus(eq(1L), eq(currentStatus), any())).thenReturn(1);
        when(purchaseInItemMapper.selectListByInId(1L)).thenReturn(List.of(
                new ErpPurchaseInItemDO().setId(11L).setInId(1L).setProductId(100L)
                        .setWarehouseId(2L).setCount(new BigDecimal("3"))
                        .setProductPrice(new BigDecimal("8"))));
        lenient().when(stockService.receiveFromInTransit(any(), any(), any(), any()))
                .thenReturn(new ErpStockCostSnapshot(
                        new BigDecimal("8"), new BigDecimal("24.000000"),
                        new BigDecimal("13"), new BigDecimal("8")));
        lenient().when(stockService.unreceiveToInTransit(any(), any(), any(), any()))
                .thenReturn(new ErpStockCostSnapshot(
                        new BigDecimal("8"), new BigDecimal("24.000000"),
                        new BigDecimal("10"), new BigDecimal("8")));
        when(purchaseInMapper.selectListByOrderIdAndStatus(eq(9L), any()))
                .thenReturn(Collections.emptyList());
        when(purchaseInMapper.selectListByOrderId(9L)).thenReturn(Collections.emptyList());
        when(purchaseInItemMapper.selectOrderItemCountSumMapByInIds(any()))
                .thenReturn(Collections.emptyMap());
        when(purchaseOrderService.getPurchaseOrderItemListByOrderId(9L))
                .thenReturn(Collections.emptyList());
        when(productService.getProductVOMap(any())).thenReturn(Collections.emptyMap());
        lenient().when(stockService.getStock(any(), any())).thenReturn(
                new ErpStockDO().setCount(new BigDecimal("10")).setReservedCount(BigDecimal.ZERO));
        lenient().when(purchaseReturnMapper.selectListByOrderIdAndStatus(eq(9L), any()))
                .thenReturn(Collections.emptyList());
    }

}
