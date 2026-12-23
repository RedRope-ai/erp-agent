package cn.iocoder.yudao.module.erp.service.sale;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.in.ErpPurchaseInSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.out.ErpSaleOutSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseOrderMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.common.ErpBusinessModeEnum;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.purchase.ErpPurchaseInService;
import cn.iocoder.yudao.module.erp.service.purchase.ErpPurchaseOrderService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockService;
import cn.iocoder.yudao.module.erp.service.stock.ErpWarehouseService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.DROPSHIP_SALE_ACCOUNT_REQUIRED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 直发过账：入库 +Q、出库 −Q，直发仓 count 净 0。
 */
public class ErpDropshipPostServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpDropshipPostServiceImpl dropshipPostService;

    @Mock
    private ErpSaleOrderMapper saleOrderMapper;
    @Mock
    private ErpPurchaseOrderMapper purchaseOrderMapper;
    @Mock
    private ErpSaleOrderService saleOrderService;
    @Mock
    private ErpPurchaseOrderService purchaseOrderService;
    @Mock
    private ErpPurchaseInService purchaseInService;
    @Mock
    private ErpSaleOutService saleOutService;
    @Mock
    private ErpWarehouseService warehouseService;
    @Mock
    private ErpStockService stockService;
    @Mock
    private ErpProductService productService;

    @Test
    public void testPost_stockUnchanged() {
        when(saleOrderMapper.selectById(1L)).thenReturn(approvedDropship());
        when(purchaseOrderMapper.selectListBySaleOrderId(1L)).thenReturn(List.of(
                new ErpPurchaseOrderDO().setId(8L).setStatus(ErpAuditStatus.APPROVE.getStatus())
                        .setAccountId(7L).setDiscountPercent(BigDecimal.ZERO)));
        when(warehouseService.requireDropshipWarehouse()).thenReturn(new ErpWarehouseDO().setId(9L));
        when(saleOrderService.getSaleOrderItemListByOrderId(1L)).thenReturn(List.of(
                new ErpSaleOrderItemDO().setId(3L).setProductId(100L).setProductUnitId(1L)
                        .setProductPrice(new BigDecimal("10")).setCount(new BigDecimal("5"))
                        .setOutCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO)));
        when(stockService.getStock(100L, 9L)).thenReturn(new ErpStockDO().setCount(BigDecimal.ZERO));
        when(purchaseOrderService.getPurchaseOrderItemListByOrderId(8L)).thenReturn(List.of(
                new ErpPurchaseOrderItemDO().setId(4L).setProductId(100L).setProductUnitId(1L)
                        .setProductPrice(new BigDecimal("6")).setCount(new BigDecimal("5"))
                        .setInCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO)));
        when(purchaseInService.createPurchaseIn(any())).thenReturn(11L);
        when(saleOutService.createSaleOut(any())).thenReturn(21L);

        dropshipPostService.post(1L);

        ArgumentCaptor<ErpPurchaseInSaveReqVO> inCaptor = ArgumentCaptor.forClass(ErpPurchaseInSaveReqVO.class);
        verify(purchaseInService).createPurchaseIn(inCaptor.capture());
        assertEquals(0, BigDecimal.ZERO.compareTo(inCaptor.getValue().getOtherPrice()));
        ArgumentCaptor<ErpSaleOutSaveReqVO> outCaptor = ArgumentCaptor.forClass(ErpSaleOutSaveReqVO.class);
        verify(saleOutService).createSaleOut(outCaptor.capture());
        assertEquals(0, BigDecimal.ZERO.compareTo(outCaptor.getValue().getOtherPrice()));
        verify(purchaseInService).updatePurchaseInStatus(11L, ErpAuditStatus.APPROVE.getStatus());
        verify(saleOutService).updateSaleOutStatus(21L, ErpAuditStatus.APPROVE.getStatus());
        verify(stockService, never()).reserve(any(), any(), any());
        verify(saleOrderMapper).updateById(any(ErpSaleOrderDO.class));
    }

    @Test
    public void testUnpost_unapproveOutThenIn() {
        when(saleOrderMapper.selectById(1L)).thenReturn(approvedDropship()
                .setDropshipPosted(true).setDropshipOutId(21L).setDropshipInIds("11"));
        when(saleOrderService.getSaleOrderItemListByOrderId(1L)).thenReturn(List.of(
                new ErpSaleOrderItemDO().setProductId(100L)));
        when(warehouseService.requireDropshipWarehouse()).thenReturn(new ErpWarehouseDO().setId(9L));
        when(stockService.getStock(100L, 9L)).thenReturn(new ErpStockDO().setCount(BigDecimal.ZERO));

        dropshipPostService.unpost(1L);

        verify(saleOutService).updateSaleOutStatus(eq(21L), eq(ErpAuditStatus.PROCESS.getStatus()), any());
        verify(saleOutService).deleteSaleOut(List.of(21L));
        verify(purchaseInService).updatePurchaseInStatus(eq(11L), eq(ErpAuditStatus.PROCESS.getStatus()), any());
        verify(purchaseInService).deletePurchaseIn(List.of(11L));
    }

    @Test
    public void testPost_accountRequired() {
        when(saleOrderMapper.selectById(1L)).thenReturn(approvedDropship().setAccountId(null));
        when(purchaseOrderMapper.selectListBySaleOrderId(1L)).thenReturn(List.of(
                new ErpPurchaseOrderDO().setId(8L).setStatus(ErpAuditStatus.APPROVE.getStatus())));

        assertServiceException(() -> dropshipPostService.post(1L), DROPSHIP_SALE_ACCOUNT_REQUIRED);
        verify(purchaseInService, never()).createPurchaseIn(any());
        verify(saleOutService, never()).createSaleOut(any());
    }

    @Test
    public void testPost_purchaseAccountRequired() {
        when(saleOrderMapper.selectById(1L)).thenReturn(approvedDropship());
        when(purchaseOrderMapper.selectListBySaleOrderId(1L)).thenReturn(List.of(
                new ErpPurchaseOrderDO().setId(8L).setStatus(ErpAuditStatus.APPROVE.getStatus())
                        .setAccountId(null)));

        assertServiceException(() -> dropshipPostService.post(1L), DROPSHIP_SALE_ACCOUNT_REQUIRED);
        verify(purchaseInService, never()).createPurchaseIn(any());
    }

    private static ErpSaleOrderDO approvedDropship() {
        return new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode())
                .setAccountId(7L)
                .setDropshipPosted(false)
                .setDiscountPercent(BigDecimal.ZERO);
    }

}
