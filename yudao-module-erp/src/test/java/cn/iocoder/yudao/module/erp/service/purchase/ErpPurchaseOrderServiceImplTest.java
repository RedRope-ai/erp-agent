package cn.iocoder.yudao.module.erp.service.purchase;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.order.ErpPurchaseOrderSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierProductDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseOrderItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseOrderMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierProductMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpBizNoDuplicateService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockPeriodCloseService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockService;
import cn.iocoder.yudao.module.erp.service.stock.ErpWarehouseService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_ORDER_CLOSE_FAIL_EXISTS_UNAPPROVED_IN;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_ORDER_PRODUCT_NOT_IN_SUPPLIER;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_ORDER_CLOSE_FAIL_NO_REMAIN;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_ORDER_ITEM_IN_FAIL_PRODUCT_EXCEED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.PURCHASE_ORDER_ITEM_RETURN_FAIL_IN_EXCEED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * {@link ErpPurchaseOrderServiceImpl} 的单元测试类
 *
 * @author 芋道源码
 */
public class ErpPurchaseOrderServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpPurchaseOrderServiceImpl purchaseOrderService;

    @Mock
    private ErpPurchaseOrderMapper purchaseOrderMapper;
    @Mock
    private ErpPurchaseOrderItemMapper purchaseOrderItemMapper;
    @Mock
    private ErpPurchaseInMapper purchaseInMapper;
    @Mock
    private ErpProductService productService;
    @Mock
    private ErpStockService stockService;
    @Mock
    private ErpWarehouseService warehouseService;
    @Mock
    private ErpSupplierService supplierService;
    @Mock
    private ErpSupplierProductMapper supplierProductMapper;
    @Mock
    private ErpStockPeriodCloseService periodCloseService;
    @Mock
    private ErpBizNoDuplicateService bizNoDuplicateService;

    @Test
    public void testCreatePurchaseOrder_productNotInSupplier() {
        ErpPurchaseOrderSaveReqVO.Item item = new ErpPurchaseOrderSaveReqVO.Item()
                .setWarehouseId(2L).setProductId(4010L).setProductUnitId(1L)
                .setProductPrice(BigDecimal.ONE).setCount(BigDecimal.ONE);
        ErpPurchaseOrderSaveReqVO reqVO = new ErpPurchaseOrderSaveReqVO()
                .setSupplierId(2001L).setItems(List.of(item));
        when(warehouseService.validWarehouseList(any())).thenReturn(Collections.emptyList());
        when(productService.validProductList(any())).thenReturn(List.of(
                new ErpProductDO().setId(4010L).setName("联想笔记本").setUnitId(1L)));
        when(supplierService.validateSupplier(2001L)).thenReturn(new ErpSupplierDO().setId(2001L));
        when(supplierProductMapper.selectListBySupplierId(2001L)).thenReturn(List.of(
                new ErpSupplierProductDO().setProductId(4001L)));
        when(productService.getProduct(4010L)).thenReturn(new ErpProductDO().setId(4010L).setName("联想笔记本"));

        assertServiceException(() -> purchaseOrderService.createPurchaseOrder(reqVO),
                PURCHASE_ORDER_PRODUCT_NOT_IN_SUPPLIER, "联想笔记本");
        verify(purchaseOrderMapper, never()).insert(any(ErpPurchaseOrderDO.class));
    }

    @Test
    public void testUpdatePurchaseOrderInCount_sameValueDifferentScale() {
        // mock 数据
        ErpPurchaseOrderItemDO item = new ErpPurchaseOrderItemDO().setId(10L).setProductId(100L)
                .setCount(new BigDecimal("5")).setInCount(new BigDecimal("1.0"));
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));

        // 调用
        purchaseOrderService.updatePurchaseOrderInCount(1L, Map.of(10L, new BigDecimal("1.00")));
        // 断言：订单项数值未变化，不更新
        verify(purchaseOrderItemMapper, never()).updateById(any(ErpPurchaseOrderItemDO.class));
        verify(purchaseOrderMapper).updateById(any(ErpPurchaseOrderDO.class));
    }

    @Test
    public void testUpdatePurchaseOrderInCount_changed() {
        // mock 数据
        ErpPurchaseOrderItemDO item = new ErpPurchaseOrderItemDO().setId(10L).setProductId(100L)
                .setCount(new BigDecimal("5")).setInCount(new BigDecimal("1.0"));
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));

        // 调用
        purchaseOrderService.updatePurchaseOrderInCount(1L, Map.of(10L, new BigDecimal("2")));
        // 断言
        ArgumentCaptor<ErpPurchaseOrderItemDO> captor = ArgumentCaptor.forClass(ErpPurchaseOrderItemDO.class);
        verify(purchaseOrderItemMapper).updateById(captor.capture());
        assertEquals(10L, captor.getValue().getId());
        assertEquals(new BigDecimal("2"), captor.getValue().getInCount());
    }

    @Test
    public void testUpdatePurchaseOrderInCount_exceed() {
        // mock 数据
        ErpPurchaseOrderItemDO item = new ErpPurchaseOrderItemDO().setId(10L).setProductId(100L)
                .setCount(new BigDecimal("5")).setInCount(new BigDecimal("1.0"));
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));
        when(productService.getProduct(100L)).thenReturn(new ErpProductDO().setId(100L).setName("商品"));

        // 调用，并断言
        assertServiceException(() -> purchaseOrderService.updatePurchaseOrderInCount(1L,
                Map.of(10L, new BigDecimal("5.01"))), PURCHASE_ORDER_ITEM_IN_FAIL_PRODUCT_EXCEED, "商品", item.getCount());
        verify(purchaseOrderItemMapper, never()).updateById(any(ErpPurchaseOrderItemDO.class));
    }

    @Test
    public void testUpdatePurchaseOrderReturnCount_sameValueDifferentScale() {
        // mock 数据
        ErpPurchaseOrderItemDO item = new ErpPurchaseOrderItemDO().setId(10L).setProductId(100L)
                .setInCount(new BigDecimal("3")).setReturnCount(new BigDecimal("1.0"));
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));

        // 调用
        purchaseOrderService.updatePurchaseOrderReturnCount(1L, Map.of(10L, new BigDecimal("1.00")));
        // 断言：订单项数值未变化，不更新
        verify(purchaseOrderItemMapper, never()).updateById(any(ErpPurchaseOrderItemDO.class));
        verify(purchaseOrderMapper).updateById(any(ErpPurchaseOrderDO.class));
    }

    @Test
    public void testUpdatePurchaseOrderReturnCount_exceed() {
        // mock 数据
        ErpPurchaseOrderItemDO item = new ErpPurchaseOrderItemDO().setId(10L).setProductId(100L)
                .setInCount(new BigDecimal("3")).setReturnCount(new BigDecimal("1.0"));
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));
        when(productService.getProduct(100L)).thenReturn(new ErpProductDO().setId(100L).setName("商品"));

        // 调用，并断言
        assertServiceException(() -> purchaseOrderService.updatePurchaseOrderReturnCount(1L,
                Map.of(10L, new BigDecimal("3.5"))), PURCHASE_ORDER_ITEM_RETURN_FAIL_IN_EXCEED, "商品", item.getInCount());
        verify(purchaseOrderItemMapper, never()).updateById(any(ErpPurchaseOrderItemDO.class));
    }

    @Test
    public void testUpdatePurchaseOrderStatus_approveAddsInTransit() {
        when(purchaseOrderMapper.selectById(1L)).thenReturn(new ErpPurchaseOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus())
                .setInCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO));
        when(purchaseOrderMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpPurchaseOrderItemDO().setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("5")).setInCount(new BigDecimal("1")),
                new ErpPurchaseOrderItemDO().setProductId(101L).setWarehouseId(null)
                        .setCount(new BigDecimal("3")).setInCount(BigDecimal.ZERO)));

        purchaseOrderService.updatePurchaseOrderStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(stockService).addInTransit(100L, 2L, new BigDecimal("4"));
        verify(stockService, never()).addInTransit(eq(101L), any(), any());
    }

    @Test
    public void testUpdatePurchaseOrderStatus_processRemovesInTransit() {
        when(purchaseOrderMapper.selectById(1L)).thenReturn(new ErpPurchaseOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setInCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO));
        when(purchaseOrderMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.APPROVE.getStatus()), any()))
                .thenReturn(1);
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpPurchaseOrderItemDO().setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("5")).setInCount(BigDecimal.ZERO)));

        purchaseOrderService.updatePurchaseOrderStatus(1L, ErpAuditStatus.PROCESS.getStatus());

        verify(stockService).removeInTransit(100L, 2L, new BigDecimal("5"));
    }

    @Test
    public void testClosePurchaseOrder_removesInTransitRemain() {
        when(purchaseOrderMapper.selectById(1L)).thenReturn(new ErpPurchaseOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setInCount(new BigDecimal("3")).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpPurchaseOrderItemDO().setId(10L).setOrderId(1L).setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("10")).setInCount(new BigDecimal("3")).setClosedCount(BigDecimal.ZERO)));

        purchaseOrderService.closePurchaseOrder(1L);

        verify(stockService).removeInTransit(100L, 2L, new BigDecimal("7"));
        ArgumentCaptor<ErpPurchaseOrderItemDO> itemCaptor = ArgumentCaptor.forClass(ErpPurchaseOrderItemDO.class);
        verify(purchaseOrderItemMapper).updateById(itemCaptor.capture());
        assertEquals(new BigDecimal("7"), itemCaptor.getValue().getClosedCount());
    }

    @Test
    public void testClosePurchaseOrder_noRemain() {
        when(purchaseOrderMapper.selectById(1L)).thenReturn(new ErpPurchaseOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setInCount(new BigDecimal("10")).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpPurchaseOrderItemDO().setId(10L).setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("10")).setInCount(new BigDecimal("10")).setClosedCount(BigDecimal.ZERO)));

        assertServiceException(() -> purchaseOrderService.closePurchaseOrder(1L), PURCHASE_ORDER_CLOSE_FAIL_NO_REMAIN);
        verify(stockService, never()).removeInTransit(any(), any(), any());
    }

    @Test
    public void testClosePurchaseOrder_unapprovedInBlocked() {
        when(purchaseOrderMapper.selectById(1L)).thenReturn(new ErpPurchaseOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setInCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));
        when(purchaseInMapper.selectListByOrderIdAndStatusNot(1L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(List.of(new ErpPurchaseInDO().setId(20L).setNo("CGRK20261207000009")
                        .setStatus(ErpAuditStatus.PROCESS.getStatus())));

        assertServiceException(() -> purchaseOrderService.closePurchaseOrder(1L),
                PURCHASE_ORDER_CLOSE_FAIL_EXISTS_UNAPPROVED_IN, "CGRK20261207000009");
        verify(stockService, never()).removeInTransit(any(), any(), any());
        verify(purchaseOrderItemMapper, never()).updateById(any(ErpPurchaseOrderItemDO.class));
    }

    @Test
    public void testUpdatePurchaseOrderInCount_exceedAfterClose() {
        ErpPurchaseOrderItemDO item = new ErpPurchaseOrderItemDO().setId(10L).setProductId(100L)
                .setCount(new BigDecimal("5")).setInCount(new BigDecimal("1")).setClosedCount(new BigDecimal("2"));
        when(purchaseOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));
        when(productService.getProduct(100L)).thenReturn(new ErpProductDO().setId(100L).setName("商品"));

        assertServiceException(() -> purchaseOrderService.updatePurchaseOrderInCount(1L,
                Map.of(10L, new BigDecimal("4"))), PURCHASE_ORDER_ITEM_IN_FAIL_PRODUCT_EXCEED, "商品", new BigDecimal("3"));
        verify(purchaseOrderItemMapper, never()).updateById(any(ErpPurchaseOrderItemDO.class));
    }

    @Test
    public void testDeletePurchaseOrder_releasesZombieNoBeforeDelete() {
        when(purchaseOrderMapper.selectByIds(List.of(12L))).thenReturn(List.of(
                new ErpPurchaseOrderDO().setId(12L).setNo("CGDD20261209000003")
                        .setStatus(ErpAuditStatus.PROCESS.getStatus())));

        purchaseOrderService.deletePurchaseOrder(List.of(12L));

        InOrder inOrder = inOrder(bizNoDuplicateService, purchaseOrderMapper);
        inOrder.verify(bizNoDuplicateService).releaseDeletedNo(
                ErpBizNoDuplicateService.PURCHASE_ORDER, "CGDD20261209000003", 12L);
        inOrder.verify(purchaseOrderMapper).deleteById(12L);
    }

}
