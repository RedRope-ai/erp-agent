package cn.iocoder.yudao.module.erp.service.purchase;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseReturnDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseReturnItemDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.stock.ErpStockRecordBizTypeEnum;
import cn.iocoder.yudao.module.erp.service.stock.ErpBizNoDuplicateService;
import cn.iocoder.yudao.module.erp.service.stock.ErpSerialNumberService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockPeriodCloseService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockRecordService;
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
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_RETURN_FAIL_REFUND_PRICE_EXCEED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * {@link ErpPurchaseReturnServiceImpl} 的单元测试类
 *
 * @author 芋道源码
 */
public class ErpPurchaseReturnServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpPurchaseReturnServiceImpl purchaseReturnService;

    @Mock
    private ErpPurchaseReturnMapper purchaseReturnMapper;
    @Mock
    private ErpPurchaseReturnItemMapper purchaseReturnItemMapper;
    @Mock
    private ErpPurchaseInMapper purchaseInMapper;
    @Mock
    private ErpPurchaseInItemMapper purchaseInItemMapper;
    @Mock
    private ErpStockRecordService stockRecordService;
    @Mock
    private ErpStockPeriodCloseService periodCloseService;
    @Mock
    private ErpSerialNumberService serialNumberService;
    @Mock
    private ErpBizNoDuplicateService bizNoDuplicateService;

    @Test
    public void testUpdatePurchaseReturnRefundPrice_sameValueDifferentScale() {
        // mock 数据
        when(purchaseReturnMapper.selectById(1L)).thenReturn(new ErpPurchaseReturnDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setRefundPrice(new BigDecimal("1.0")));

        // 调用
        purchaseReturnService.updatePurchaseReturnRefundPrice(1L, new BigDecimal("1.00"));
        // 断言：金额未变化，不更新
        verify(purchaseReturnMapper, never()).updateById(any(ErpPurchaseReturnDO.class));
    }

    @Test
    public void testUpdatePurchaseReturnRefundPrice_changed() {
        // mock 数据
        when(purchaseReturnMapper.selectById(1L)).thenReturn(new ErpPurchaseReturnDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setRefundPrice(new BigDecimal("1.0")));

        // 调用
        purchaseReturnService.updatePurchaseReturnRefundPrice(1L, new BigDecimal("10.00"));
        // 断言
        ArgumentCaptor<ErpPurchaseReturnDO> captor = ArgumentCaptor.forClass(ErpPurchaseReturnDO.class);
        verify(purchaseReturnMapper).updateById(captor.capture());
        assertEquals(1L, captor.getValue().getId());
        assertEquals(new BigDecimal("10.00"), captor.getValue().getRefundPrice());
    }

    @Test
    public void testUpdatePurchaseReturnRefundPrice_exceed() {
        // mock 数据
        when(purchaseReturnMapper.selectById(1L)).thenReturn(new ErpPurchaseReturnDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setRefundPrice(new BigDecimal("1.0")));

        // 调用，并断言
        assertServiceException(() -> purchaseReturnService.updatePurchaseReturnRefundPrice(1L, new BigDecimal("10.01")),
                PURCHASE_RETURN_FAIL_REFUND_PRICE_EXCEED, new BigDecimal("10.01"), new BigDecimal("10.00"));
        verify(purchaseReturnMapper, never()).updateById(any(ErpPurchaseReturnDO.class));
    }

    @Test
    public void testUpdatePurchaseReturnStatus_approveSnapshotsCostWithoutChangingUnitCost() {
        when(purchaseReturnMapper.selectById(1L)).thenReturn(new ErpPurchaseReturnDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus()).setNo("CGTH001").setOrderId(9L)
                .setRefundPrice(BigDecimal.ZERO));
        when(purchaseReturnMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);
        when(purchaseReturnItemMapper.selectListByReturnId(1L)).thenReturn(List.of(
                new ErpPurchaseReturnItemDO().setId(21L).setReturnId(1L).setOrderItemId(10L)
                        .setProductId(100L).setWarehouseId(2L).setCount(new BigDecimal("3"))
                        .setSerialNos("SN1,SN2,SN3")));
        when(purchaseReturnMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(Collections.emptyList());
        when(purchaseReturnItemMapper.selectOrderItemCountSumMapByReturnIds(List.of(1L)))
                .thenReturn(Map.of(10L, new BigDecimal("3")));
        when(purchaseInMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(List.of(new ErpPurchaseInDO().setId(30L)));
        when(purchaseInItemMapper.selectOrderItemCountSumMapByInIds(List.of(30L)))
                .thenReturn(Map.of(10L, new BigDecimal("3")));
        when(stockRecordService.createStockRecord(any())).thenReturn(new ErpStockCostSnapshot(
                new BigDecimal("8"), new BigDecimal("24.000000"),
                new BigDecimal("5"), new BigDecimal("8")));

        purchaseReturnService.updatePurchaseReturnStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        ArgumentCaptor<ErpStockRecordCreateReqBO> captor = ArgumentCaptor.forClass(ErpStockRecordCreateReqBO.class);
        verify(stockRecordService).createStockRecord(captor.capture());
        assertNull(captor.getValue().getCostPrice());
        assertEquals(new BigDecimal("-3"), captor.getValue().getCount());
        verify(serialNumberService).purchaseReturn(100L, 2L, "SN1,SN2,SN3", new BigDecimal("3"),
                ErpStockRecordBizTypeEnum.PURCHASE_RETURN.getType(), 1L, 21L);
    }

}
