package cn.iocoder.yudao.module.erp.service.sale;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.order.ErpSaleOrderSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierProductMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.common.ErpBusinessModeEnum;
import cn.iocoder.yudao.module.erp.service.finance.ErpAccountService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpBizNoDuplicateService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockPeriodCloseService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.DROPSHIP_ITEM_SUPPLIER_PRODUCT_EMPTY;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.DROPSHIP_ITEM_SUPPLIER_PRODUCT_MISMATCH;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.DROPSHIP_SALE_ACCOUNT_REQUIRED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_ACCOUNT_REQUIRED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_CLOSE_FAIL_EXISTS_UNAPPROVED_OUT;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_CLOSE_FAIL_NO_REMAIN;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_ITEM_OUT_FAIL_PRODUCT_EXCEED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_ITEM_RETURN_FAIL_OUT_EXCEED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * {@link ErpSaleOrderServiceImpl} 的单元测试类
 *
 * @author 芋道源码
 */
public class ErpSaleOrderServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpSaleOrderServiceImpl saleOrderService;

    @Mock
    private ErpSaleOrderMapper saleOrderMapper;
    @Mock
    private ErpSaleOrderItemMapper saleOrderItemMapper;
    @Mock
    private ErpSaleOutMapper saleOutMapper;
    @Mock
    private ErpProductService productService;
    @Mock
    private ErpCustomerService customerService;
    @Mock
    private ErpStockService stockService;
    @Mock
    private ErpStockPeriodCloseService periodCloseService;
    @Mock
    private ErpBizNoDuplicateService bizNoDuplicateService;
    @Mock
    private ErpOrderMilestoneService milestoneService;
    @Mock
    private ErpAccountService accountService;
    @Mock
    private ErpSupplierProductMapper supplierProductMapper;

    @Test
    public void testCreateSaleOrder_dropshipAccountRequired() {
        ErpSaleOrderSaveReqVO reqVO = new ErpSaleOrderSaveReqVO();
        reqVO.setCustomerId(1L);
        reqVO.setOrderTime(LocalDateTime.now());
        reqVO.setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode());
        ErpSaleOrderSaveReqVO.Item item = new ErpSaleOrderSaveReqVO.Item();
        item.setProductId(100L);
        item.setProductUnitId(1L);
        item.setProductPrice(BigDecimal.TEN);
        item.setCount(BigDecimal.ONE);
        item.setSupplierId(5L);
        reqVO.setItems(List.of(item));
        when(productService.validProductList(any())).thenReturn(List.of(
                new ErpProductDO().setId(100L).setUnitId(1L)));
        when(supplierProductMapper.selectListByProductId(100L)).thenReturn(List.of(
                new ErpSupplierProductDO().setProductId(100L).setSupplierId(5L)));

        assertServiceException(() -> saleOrderService.createSaleOrder(reqVO), SALE_ORDER_ACCOUNT_REQUIRED);
        verify(accountService, never()).validateAccount(any());
        verify(saleOrderMapper, never()).insert(any(ErpSaleOrderDO.class));
    }

    @Test
    public void testUpdateSaleOrderOutCount_sameValueDifferentScale() {
        // mock 数据
        ErpSaleOrderItemDO item = new ErpSaleOrderItemDO().setId(10L).setProductId(100L)
                .setCount(new BigDecimal("5")).setOutCount(new BigDecimal("1.0"));
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));

        // 调用
        saleOrderService.updateSaleOrderOutCount(1L, Map.of(10L, new BigDecimal("1.00")));
        // 断言：订单项数值未变化，不更新
        verify(saleOrderItemMapper, never()).updateById(any(ErpSaleOrderItemDO.class));
        verify(saleOrderMapper).updateById(any(ErpSaleOrderDO.class));
    }

    @Test
    public void testUpdateSaleOrderOutCount_exceed() {
        // mock 数据
        ErpSaleOrderItemDO item = new ErpSaleOrderItemDO().setId(10L).setProductId(100L)
                .setCount(new BigDecimal("5")).setOutCount(new BigDecimal("1.0"));
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));
        when(productService.getProduct(100L)).thenReturn(new ErpProductDO().setId(100L).setName("商品"));

        // 调用，并断言
        assertServiceException(() -> saleOrderService.updateSaleOrderOutCount(1L,
                Map.of(10L, new BigDecimal("5.01"))), SALE_ORDER_ITEM_OUT_FAIL_PRODUCT_EXCEED, "商品", item.getCount());
        verify(saleOrderItemMapper, never()).updateById(any(ErpSaleOrderItemDO.class));
    }

    @Test
    public void testUpdateSaleOrderReturnCount_sameValueDifferentScale() {
        // mock 数据
        ErpSaleOrderItemDO item = new ErpSaleOrderItemDO().setId(10L).setProductId(100L)
                .setOutCount(new BigDecimal("3")).setReturnCount(new BigDecimal("1.0"));
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));

        // 调用
        saleOrderService.updateSaleOrderReturnCount(1L, Map.of(10L, new BigDecimal("1.00")));
        // 断言：订单项数值未变化，不更新
        verify(saleOrderItemMapper, never()).updateById(any(ErpSaleOrderItemDO.class));
        verify(saleOrderMapper).updateById(any(ErpSaleOrderDO.class));
    }

    @Test
    public void testUpdateSaleOrderReturnCount_changed() {
        // mock 数据
        ErpSaleOrderItemDO item = new ErpSaleOrderItemDO().setId(10L).setProductId(100L)
                .setOutCount(new BigDecimal("3")).setReturnCount(new BigDecimal("1.0"));
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));

        // 调用
        saleOrderService.updateSaleOrderReturnCount(1L, Map.of(10L, new BigDecimal("3")));
        // 断言
        ArgumentCaptor<ErpSaleOrderItemDO> captor = ArgumentCaptor.forClass(ErpSaleOrderItemDO.class);
        verify(saleOrderItemMapper).updateById(captor.capture());
        assertEquals(10L, captor.getValue().getId());
        assertEquals(new BigDecimal("3"), captor.getValue().getReturnCount());
    }

    @Test
    public void testUpdateSaleOrderReturnCount_exceed() {
        // mock 数据
        ErpSaleOrderItemDO item = new ErpSaleOrderItemDO().setId(10L).setProductId(100L)
                .setOutCount(new BigDecimal("3")).setReturnCount(new BigDecimal("1.0"));
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));
        when(productService.getProduct(100L)).thenReturn(new ErpProductDO().setId(100L).setName("商品"));

        // 调用，并断言
        assertServiceException(() -> saleOrderService.updateSaleOrderReturnCount(1L,
                Map.of(10L, new BigDecimal("3.5"))), SALE_ORDER_ITEM_RETURN_FAIL_OUT_EXCEED, "商品", item.getOutCount());
        verify(saleOrderItemMapper, never()).updateById(any(ErpSaleOrderItemDO.class));
    }

    @Test
    public void testUpdateSaleOrderStatus_approveReservesRemain() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus())
                .setOutCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO));
        when(saleOrderMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpSaleOrderItemDO().setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("5")).setOutCount(new BigDecimal("1")),
                new ErpSaleOrderItemDO().setProductId(101L).setWarehouseId(null)
                        .setCount(new BigDecimal("3")).setOutCount(BigDecimal.ZERO)));

        saleOrderService.updateSaleOrderStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(stockService).reserve(100L, 2L, new BigDecimal("4"));
        verify(stockService, never()).reserve(eq(101L), any(), any());
    }

    @Test
    public void testUpdateSaleOrderStatus_processUnreservesRemain() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setOutCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO));
        when(saleOrderMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.APPROVE.getStatus()), any()))
                .thenReturn(1);
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpSaleOrderItemDO().setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("5")).setOutCount(BigDecimal.ZERO)));

        saleOrderService.updateSaleOrderStatus(1L, ErpAuditStatus.PROCESS.getStatus());

        verify(stockService).unreserve(100L, 2L, new BigDecimal("5"));
    }

    @Test
    public void testCloseSaleOrder_unreservesRemain() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setOutCount(new BigDecimal("3")).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpSaleOrderItemDO().setId(10L).setOrderId(1L).setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("10")).setOutCount(new BigDecimal("3")).setClosedCount(BigDecimal.ZERO)));

        saleOrderService.closeSaleOrder(1L);

        verify(stockService).unreserve(100L, 2L, new BigDecimal("7"));
        ArgumentCaptor<ErpSaleOrderItemDO> itemCaptor = ArgumentCaptor.forClass(ErpSaleOrderItemDO.class);
        verify(saleOrderItemMapper).updateById(itemCaptor.capture());
        assertEquals(new BigDecimal("7"), itemCaptor.getValue().getClosedCount());
        ArgumentCaptor<ErpSaleOrderDO> orderCaptor = ArgumentCaptor.forClass(ErpSaleOrderDO.class);
        verify(saleOrderMapper).updateById(orderCaptor.capture());
        assertEquals(new BigDecimal("7"), orderCaptor.getValue().getClosedCount());
    }

    @Test
    public void testCloseSaleOrder_noRemain() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setOutCount(new BigDecimal("10")).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpSaleOrderItemDO().setId(10L).setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("10")).setOutCount(new BigDecimal("10")).setClosedCount(BigDecimal.ZERO)));

        assertServiceException(() -> saleOrderService.closeSaleOrder(1L), SALE_ORDER_CLOSE_FAIL_NO_REMAIN);
        verify(stockService, never()).unreserve(any(), any(), any());
    }

    @Test
    public void testCloseSaleOrder_unapprovedOutBlocked() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setOutCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));
        when(saleOutMapper.selectListByOrderIdAndStatusNot(1L, ErpAuditStatus.APPROVE.getStatus()))
                .thenReturn(List.of(new ErpSaleOutDO().setId(20L).setNo("XSCK20261207000009")
                        .setStatus(ErpAuditStatus.PROCESS.getStatus())));

        assertServiceException(() -> saleOrderService.closeSaleOrder(1L),
                SALE_ORDER_CLOSE_FAIL_EXISTS_UNAPPROVED_OUT, "XSCK20261207000009");
        verify(stockService, never()).unreserve(any(), any(), any());
        verify(saleOrderItemMapper, never()).updateById(any(ErpSaleOrderItemDO.class));
    }

    @Test
    public void testUpdateSaleOrderOutCount_exceedAfterClose() {
        ErpSaleOrderItemDO item = new ErpSaleOrderItemDO().setId(10L).setProductId(100L)
                .setCount(new BigDecimal("5")).setOutCount(new BigDecimal("1")).setClosedCount(new BigDecimal("2"));
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(Collections.singletonList(item));
        when(productService.getProduct(100L)).thenReturn(new ErpProductDO().setId(100L).setName("商品"));

        assertServiceException(() -> saleOrderService.updateSaleOrderOutCount(1L,
                Map.of(10L, new BigDecimal("4"))), SALE_ORDER_ITEM_OUT_FAIL_PRODUCT_EXCEED, "商品", new BigDecimal("3"));
        verify(saleOrderItemMapper, never()).updateById(any(ErpSaleOrderItemDO.class));
    }

    @Test
    public void testUpdateSaleOrderStatus_dropshipSkipReserve() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus())
                .setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode())
                .setAccountId(7L)
                .setOrderTime(LocalDateTime.now())
                .setOutCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));
        when(saleOrderMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);

        saleOrderService.updateSaleOrderStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(stockService, never()).reserve(any(), any(), any());
        verify(milestoneService).initForDropshipSale(1L);
        verify(accountService).validateAccount(7L);
    }

    @Test
    public void testUpdateSaleOrderStatus_dropshipAccountRequired() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus())
                .setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode())
                .setOrderTime(LocalDateTime.now())
                .setOutCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));

        assertServiceException(() -> saleOrderService.updateSaleOrderStatus(1L, ErpAuditStatus.APPROVE.getStatus()),
                DROPSHIP_SALE_ACCOUNT_REQUIRED);
        verify(saleOrderMapper, never()).updateByIdAndStatus(any(), any(), any());
        verify(accountService, never()).validateAccount(any());
    }

    @Test
    public void testCreatePurchaseOrders_accountRequired() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode())
                .setDropshipPosted(false));

        assertServiceException(() -> saleOrderService.createPurchaseOrders(1L), DROPSHIP_SALE_ACCOUNT_REQUIRED);
        verify(accountService, never()).validateAccount(any());
    }

    @Test
    public void testUpdateSaleOrderStatus_normalReserve() {
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus())
                .setBusinessMode(ErpBusinessModeEnum.NORMAL.getMode())
                .setOrderTime(LocalDateTime.now())
                .setOutCount(BigDecimal.ZERO).setReturnCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO));
        when(saleOrderMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);
        when(saleOrderItemMapper.selectListByOrderId(1L)).thenReturn(List.of(
                new ErpSaleOrderItemDO().setId(10L).setProductId(100L).setWarehouseId(2L)
                        .setCount(new BigDecimal("5")).setOutCount(BigDecimal.ZERO).setClosedCount(BigDecimal.ZERO)));

        saleOrderService.updateSaleOrderStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(stockService).reserve(eq(100L), eq(2L), eq(new BigDecimal("5")));
        verify(milestoneService, never()).initForDropshipSale(any());
    }

    @Test
    public void testGetUnpaidPrice_subtractsOrderAndOutReceipts() {
        ErpSaleOrderDO order = new ErpSaleOrderDO().setId(1L)
                .setTotalPrice(new BigDecimal("17500")).setReceiptPrice(new BigDecimal("5250"));
        when(saleOrderMapper.selectById(1L)).thenReturn(order);
        when(saleOrderMapper.selectByIds(any())).thenReturn(List.of(order));
        when(saleOutMapper.selectListByOrderIds(any())).thenReturn(List.of(
                new ErpSaleOutDO().setOrderId(1L).setReceiptPrice(BigDecimal.ZERO)));

        assertEquals(0, new BigDecimal("12250").compareTo(saleOrderService.getUnpaidPrice(1L)));
    }

    @Test
    public void testCreateSaleOrder_dropshipSupplierProductEmpty() {
        ErpSaleOrderSaveReqVO reqVO = dropshipSaveReq(2001L);
        when(productService.validProductList(any())).thenReturn(List.of(
                new ErpProductDO().setId(100L).setUnitId(1L).setName("户外折叠椅")));
        when(supplierProductMapper.selectListByProductId(100L)).thenReturn(Collections.emptyList());

        assertServiceException(() -> saleOrderService.createSaleOrder(reqVO),
                DROPSHIP_ITEM_SUPPLIER_PRODUCT_EMPTY, "户外折叠椅");
        verify(saleOrderMapper, never()).insert(any(ErpSaleOrderDO.class));
    }

    @Test
    public void testCreateSaleOrder_dropshipSupplierMismatch() {
        ErpSaleOrderSaveReqVO reqVO = dropshipSaveReq(2001L);
        when(productService.validProductList(any())).thenReturn(List.of(
                new ErpProductDO().setId(100L).setUnitId(1L).setName("户外折叠椅")));
        when(supplierProductMapper.selectListByProductId(100L)).thenReturn(List.of(
                new ErpSupplierProductDO().setProductId(100L).setSupplierId(2204L)));

        assertServiceException(() -> saleOrderService.createSaleOrder(reqVO),
                DROPSHIP_ITEM_SUPPLIER_PRODUCT_MISMATCH, "户外折叠椅");
        verify(saleOrderMapper, never()).insert(any(ErpSaleOrderDO.class));
    }

    private static ErpSaleOrderSaveReqVO dropshipSaveReq(Long supplierId) {
        ErpSaleOrderSaveReqVO reqVO = new ErpSaleOrderSaveReqVO();
        reqVO.setCustomerId(1L);
        reqVO.setAccountId(7L);
        reqVO.setOrderTime(LocalDateTime.now());
        reqVO.setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode());
        ErpSaleOrderSaveReqVO.Item item = new ErpSaleOrderSaveReqVO.Item();
        item.setProductId(100L);
        item.setProductUnitId(1L);
        item.setProductPrice(BigDecimal.TEN);
        item.setCount(BigDecimal.ONE);
        item.setSupplierId(supplierId);
        reqVO.setItems(List.of(item));
        return reqVO;
    }

}
