package cn.iocoder.yudao.module.erp.service.sale;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleReturnDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleReturnItemDO;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleReturnItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleReturnMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.stock.ErpStockRecordBizTypeEnum;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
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
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_ITEM_RETURN_FAIL_OUT_EXCEED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_RETURN_COST_NOT_FOUND;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_RETURN_FAIL_REFUND_PRICE_EXCEED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * {@link ErpSaleReturnServiceImpl} 的单元测试类
 *
 * @author 芋道源码
 */
public class ErpSaleReturnServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpSaleReturnServiceImpl saleReturnService;

    @Mock
    private ErpSaleReturnMapper saleReturnMapper;
    @Mock
    private ErpSaleReturnItemMapper saleReturnItemMapper;
    @Mock
    private ErpSaleOutMapper saleOutMapper;
    @Mock
    private ErpSaleOutItemMapper saleOutItemMapper;
    @Mock
    private ErpStockRecordService stockRecordService;
    @Mock
    private ErpStockPeriodCloseService periodCloseService;
    @Mock
    private ErpSerialNumberService serialNumberService;
    @Mock
    private ErpProductService productService;
    @Mock
    private ErpBizNoDuplicateService bizNoDuplicateService;

    @Test
    public void testUpdateSaleReturnRefundPrice_sameValueDifferentScale() {
        // mock 数据
        when(saleReturnMapper.selectById(1L)).thenReturn(new ErpSaleReturnDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setRefundPrice(new BigDecimal("1.0")));

        // 调用
        saleReturnService.updateSaleReturnRefundPrice(1L, new BigDecimal("1.00"));
        // 断言：金额未变化，不更新
        verify(saleReturnMapper, never()).updateById(any(ErpSaleReturnDO.class));
    }

    @Test
    public void testUpdateSaleReturnRefundPrice_changed() {
        // mock 数据
        when(saleReturnMapper.selectById(1L)).thenReturn(new ErpSaleReturnDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setRefundPrice(new BigDecimal("1.0")));

        // 调用
        saleReturnService.updateSaleReturnRefundPrice(1L, new BigDecimal("2"));
        // 断言
        ArgumentCaptor<ErpSaleReturnDO> captor = ArgumentCaptor.forClass(ErpSaleReturnDO.class);
        verify(saleReturnMapper).updateById(captor.capture());
        assertEquals(1L, captor.getValue().getId());
        assertEquals(new BigDecimal("2"), captor.getValue().getRefundPrice());
    }

    @Test
    public void testUpdateSaleReturnRefundPrice_exceed() {
        // mock 数据
        when(saleReturnMapper.selectById(1L)).thenReturn(new ErpSaleReturnDO().setId(1L)
                .setTotalPrice(new BigDecimal("10.00")).setRefundPrice(new BigDecimal("1.0")));

        // 调用，并断言
        assertServiceException(() -> saleReturnService.updateSaleReturnRefundPrice(1L, new BigDecimal("10.01")),
                SALE_RETURN_FAIL_REFUND_PRICE_EXCEED, new BigDecimal("10.01"), new BigDecimal("10.00"));
        verify(saleReturnMapper, never()).updateById(any(ErpSaleReturnDO.class));
    }

    @Test
    public void testUpdateSaleReturnStatus_approveUsesSaleOutCost() {
        when(saleReturnMapper.selectById(1L)).thenReturn(new ErpSaleReturnDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus()).setOrderId(9L).setNo("XSTH001")
                .setRefundPrice(BigDecimal.ZERO));
        when(saleReturnMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);
        when(saleReturnItemMapper.selectListByReturnId(1L)).thenReturn(List.of(
                new ErpSaleReturnItemDO().setId(21L).setReturnId(1L).setOrderItemId(10L)
                        .setProductId(100L).setWarehouseId(2L).setCount(new BigDecimal("3"))
                        .setSerialNos("SN1,SN2,SN3")));
        when(saleReturnMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(Collections.emptyList());
        when(saleReturnItemMapper.selectOrderItemCountSumMapByReturnIds(List.of(1L)))
                .thenReturn(Map.of(10L, new BigDecimal("3")));
        when(saleOutMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(List.of(new ErpSaleOutDO().setId(30L)));
        when(saleOutItemMapper.selectOrderItemCountSumMapByOutIds(List.of(30L)))
                .thenReturn(Map.of(10L, new BigDecimal("5")));
        when(saleOutItemMapper.selectListByOutIds(List.of(30L))).thenReturn(List.of(
                new ErpSaleOutItemDO().setOrderItemId(10L).setCostPrice(new BigDecimal("5"))));
        when(stockRecordService.createStockRecord(any())).thenReturn(new ErpStockCostSnapshot(
                new BigDecimal("5"), new BigDecimal("15.000000"),
                new BigDecimal("10"), new BigDecimal("5")));

        saleReturnService.updateSaleReturnStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        ArgumentCaptor<ErpStockRecordCreateReqBO> captor = ArgumentCaptor.forClass(ErpStockRecordCreateReqBO.class);
        verify(stockRecordService).createStockRecord(captor.capture());
        assertEquals(new BigDecimal("5"), captor.getValue().getCostPrice());
        assertEquals(new BigDecimal("3"), captor.getValue().getCount());
        verify(serialNumberService).saleReturn(100L, 2L, "SN1,SN2,SN3", new BigDecimal("3"),
                ErpStockRecordBizTypeEnum.SALE_RETURN.getType(), 1L, 21L);
    }

    @Test
    public void testUpdateSaleReturnStatus_approveExceedOut() {
        when(saleReturnMapper.selectById(1L)).thenReturn(new ErpSaleReturnDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus()).setOrderId(9L).setNo("XSTH001")
                .setRefundPrice(BigDecimal.ZERO));
        when(saleReturnItemMapper.selectListByReturnId(1L)).thenReturn(List.of(
                new ErpSaleReturnItemDO().setId(21L).setReturnId(1L).setOrderItemId(10L)
                        .setProductId(100L).setWarehouseId(2L).setCount(new BigDecimal("10"))));
        when(saleReturnMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(Collections.emptyList());
        when(saleReturnItemMapper.selectOrderItemCountSumMapByReturnIds(List.of(1L)))
                .thenReturn(Map.of(10L, new BigDecimal("10")));
        when(saleOutMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(List.of(new ErpSaleOutDO().setId(30L)));
        when(saleOutItemMapper.selectOrderItemCountSumMapByOutIds(List.of(30L)))
                .thenReturn(Map.of(10L, new BigDecimal("5")));
        when(productService.getProduct(100L)).thenReturn(new ErpProductDO().setName("惠普"));

        assertServiceException(() -> saleReturnService.updateSaleReturnStatus(1L, ErpAuditStatus.APPROVE.getStatus()),
                SALE_ORDER_ITEM_RETURN_FAIL_OUT_EXCEED, "惠普", new BigDecimal("5"));
        verify(saleReturnMapper, never()).updateByIdAndStatus(any(), any(), any());
    }

    @Test
    public void testUpdateSaleReturnStatus_approveWithoutOutCost() {
        when(saleReturnMapper.selectById(1L)).thenReturn(new ErpSaleReturnDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus()).setOrderId(9L).setNo("XSTH001")
                .setRefundPrice(BigDecimal.ZERO));
        when(saleReturnItemMapper.selectListByReturnId(1L)).thenReturn(List.of(
                new ErpSaleReturnItemDO().setId(21L).setReturnId(1L).setOrderItemId(10L)
                        .setProductId(100L).setWarehouseId(2L).setCount(new BigDecimal("3"))));
        when(saleReturnMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(Collections.emptyList());
        when(saleReturnItemMapper.selectOrderItemCountSumMapByReturnIds(List.of(1L)))
                .thenReturn(Map.of(10L, new BigDecimal("3")));
        when(saleOutMapper.selectListByOrderIdAndStatus(9L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(List.of(new ErpSaleOutDO().setId(30L)));
        when(saleOutItemMapper.selectOrderItemCountSumMapByOutIds(List.of(30L)))
                .thenReturn(Map.of(10L, new BigDecimal("5")));
        when(saleOutItemMapper.selectListByOutIds(List.of(30L))).thenReturn(List.of(
                new ErpSaleOutItemDO().setOrderItemId(10L)));

        assertServiceException(() -> saleReturnService.updateSaleReturnStatus(1L, ErpAuditStatus.APPROVE.getStatus()),
                SALE_RETURN_COST_NOT_FOUND);
        verify(saleReturnMapper, never()).updateByIdAndStatus(any(), any(), any());
    }

}
