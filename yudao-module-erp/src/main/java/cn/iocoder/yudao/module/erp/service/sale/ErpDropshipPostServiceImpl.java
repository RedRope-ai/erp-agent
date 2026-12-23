package cn.iocoder.yudao.module.erp.service.sale;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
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
import cn.iocoder.yudao.module.erp.service.stock.util.ErpOrderQtyUtils;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.erp.service.stock.util.ErpOrderQtyUtils.nvl;

/**
 * 直发过账：入库 PURCHASE_IN(+Q) 与出库 SALE_OUT(−Q) 成对，直发仓 count 净 0，不走预占/在途。
 */
@Service
@Validated
public class ErpDropshipPostServiceImpl implements ErpDropshipPostService {

    private static final String UNPOST_REASON = "撤销直发过账";

    @Resource
    private ErpSaleOrderMapper saleOrderMapper;
    @Resource
    private ErpPurchaseOrderMapper purchaseOrderMapper;
    @Resource
    private ErpSaleOrderService saleOrderService;
    @Resource
    private ErpPurchaseOrderService purchaseOrderService;
    @Resource
    private ErpPurchaseInService purchaseInService;
    @Resource
    private ErpSaleOutService saleOutService;
    @Resource
    private ErpWarehouseService warehouseService;
    @Resource
    private ErpStockService stockService;
    @Resource
    private ErpProductService productService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void post(Long saleOrderId) {
        ErpSaleOrderDO saleOrder = validateDropshipSale(saleOrderId);
        if (Boolean.TRUE.equals(saleOrder.getDropshipPosted())) {
            throw exception(DROPSHIP_ALREADY_POSTED);
        }
        List<ErpPurchaseOrderDO> purchaseOrders = purchaseOrderMapper.selectListBySaleOrderId(saleOrderId);
        if (CollUtil.isEmpty(purchaseOrders)) {
            throw exception(DROPSHIP_PURCHASE_NOT_CREATED);
        }
        if (saleOrder.getAccountId() == null) {
            throw exception(DROPSHIP_SALE_ACCOUNT_REQUIRED);
        }
        for (ErpPurchaseOrderDO po : purchaseOrders) {
            if (po.getAccountId() == null) {
                throw exception(DROPSHIP_SALE_ACCOUNT_REQUIRED);
            }
        }
        ErpWarehouseDO warehouse = warehouseService.requireDropshipWarehouse();
        List<ErpSaleOrderItemDO> saleItems = saleOrderService.getSaleOrderItemListByOrderId(saleOrderId);
        Map<Long, BigDecimal> snap = snapshotCount(saleItems, warehouse.getId());

        List<Long> inIds = new ArrayList<>();
        for (ErpPurchaseOrderDO po : purchaseOrders) {
            if (!ErpAuditStatus.APPROVE.getStatus().equals(po.getStatus())) {
                purchaseOrderService.updatePurchaseOrderStatus(po.getId(), ErpAuditStatus.APPROVE.getStatus());
            }
            Long inId = createAndApprovePurchaseIn(po, warehouse.getId());
            inIds.add(inId);
        }
        Long outId = createAndApproveSaleOut(saleOrder, saleItems, warehouse.getId());
        assertCountUnchanged(snap, warehouse.getId());

        saleOrderMapper.updateById(new ErpSaleOrderDO().setId(saleOrderId)
                .setDropshipPosted(true)
                .setDropshipOutId(outId)
                .setDropshipInIds(inIds.stream().map(String::valueOf).collect(Collectors.joining(","))));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unpost(Long saleOrderId) {
        ErpSaleOrderDO saleOrder = validateDropshipSale(saleOrderId);
        if (!Boolean.TRUE.equals(saleOrder.getDropshipPosted())) {
            throw exception(DROPSHIP_NOT_POSTED);
        }
        List<ErpSaleOrderItemDO> saleItems = saleOrderService.getSaleOrderItemListByOrderId(saleOrderId);
        ErpWarehouseDO warehouse = warehouseService.requireDropshipWarehouse();
        Map<Long, BigDecimal> snap = snapshotCount(saleItems, warehouse.getId());

        // 先反审出库再反审入库：出库反审后直发仓 count 回升，入库反审才不会因可用量不足失败。
        if (saleOrder.getDropshipOutId() != null) {
            saleOutService.updateSaleOutStatus(saleOrder.getDropshipOutId(),
                    ErpAuditStatus.PROCESS.getStatus(), UNPOST_REASON);
            saleOutService.deleteSaleOut(List.of(saleOrder.getDropshipOutId()));
        }
        if (StrUtil.isNotBlank(saleOrder.getDropshipInIds())) {
            for (String idStr : saleOrder.getDropshipInIds().split(",")) {
                if (StrUtil.isBlank(idStr)) {
                    continue;
                }
                Long inId = Long.valueOf(idStr.trim());
                purchaseInService.updatePurchaseInStatus(inId, ErpAuditStatus.PROCESS.getStatus(), UNPOST_REASON);
                purchaseInService.deletePurchaseIn(List.of(inId));
            }
        }
        assertCountUnchanged(snap, warehouse.getId());
        saleOrderMapper.updateById(new ErpSaleOrderDO().setId(saleOrderId)
                .setDropshipPosted(false)
                .setDropshipOutId(null)
                .setDropshipInIds(null));
    }

    private ErpSaleOrderDO validateDropshipSale(Long saleOrderId) {
        ErpSaleOrderDO saleOrder = saleOrderMapper.selectById(saleOrderId);
        if (saleOrder == null) {
            throw exception(SALE_ORDER_NOT_EXISTS);
        }
        if (!ErpBusinessModeEnum.isDropship(saleOrder.getBusinessMode())) {
            throw exception(DROPSHIP_SALE_NOT_DROPSHIP);
        }
        if (!ErpAuditStatus.APPROVE.getStatus().equals(saleOrder.getStatus())) {
            throw exception(DROPSHIP_SALE_NOT_APPROVE);
        }
        return saleOrder;
    }

    private Long createAndApprovePurchaseIn(ErpPurchaseOrderDO po, Long warehouseId) {
        List<ErpPurchaseOrderItemDO> items = purchaseOrderService.getPurchaseOrderItemListByOrderId(po.getId());
        ErpPurchaseInSaveReqVO reqVO = new ErpPurchaseInSaveReqVO();
        reqVO.setOrderId(po.getId());
        reqVO.setAccountId(po.getAccountId());
        reqVO.setInTime(LocalDateTime.now());
        reqVO.setDiscountPercent(po.getDiscountPercent() != null ? po.getDiscountPercent() : BigDecimal.ZERO);
        reqVO.setOtherPrice(BigDecimal.ZERO);
        reqVO.setRemark("直发过账");
        reqVO.setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode());
        List<ErpPurchaseInSaveReqVO.Item> inItems = new ArrayList<>();
        for (ErpPurchaseOrderItemDO item : items) {
            BigDecimal remain = ErpOrderQtyUtils.remainOpenPurchase(item);
            if (remain.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            ErpPurchaseInSaveReqVO.Item inItem = new ErpPurchaseInSaveReqVO.Item();
            inItem.setOrderItemId(item.getId());
            inItem.setWarehouseId(warehouseId);
            inItem.setProductId(item.getProductId());
            inItem.setProductUnitId(item.getProductUnitId());
            inItem.setProductPrice(item.getProductPrice());
            inItem.setCount(remain);
            inItem.setTaxPercent(item.getTaxPercent());
            inItems.add(inItem);
        }
        if (CollUtil.isEmpty(inItems)) {
            throw exception(DROPSHIP_PURCHASE_NOT_CREATED);
        }
        reqVO.setItems(inItems);
        Long inId = purchaseInService.createPurchaseIn(reqVO);
        purchaseInService.updatePurchaseInStatus(inId, ErpAuditStatus.APPROVE.getStatus());
        return inId;
    }

    private Long createAndApproveSaleOut(ErpSaleOrderDO saleOrder, List<ErpSaleOrderItemDO> saleItems,
                                         Long warehouseId) {
        ErpSaleOutSaveReqVO reqVO = new ErpSaleOutSaveReqVO();
        reqVO.setOrderId(saleOrder.getId());
        reqVO.setAccountId(saleOrder.getAccountId());
        reqVO.setSaleUserId(saleOrder.getSaleUserId());
        reqVO.setOutTime(LocalDateTime.now());
        reqVO.setDiscountPercent(saleOrder.getDiscountPercent() != null ? saleOrder.getDiscountPercent() : BigDecimal.ZERO);
        reqVO.setOtherPrice(BigDecimal.ZERO);
        reqVO.setRemark("直发过账");
        reqVO.setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode());
        List<ErpSaleOutSaveReqVO.Item> outItems = new ArrayList<>();
        for (ErpSaleOrderItemDO item : saleItems) {
            BigDecimal remain = ErpOrderQtyUtils.remainOpenSale(item);
            if (remain.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            ErpSaleOutSaveReqVO.Item outItem = new ErpSaleOutSaveReqVO.Item();
            outItem.setOrderItemId(item.getId());
            outItem.setWarehouseId(warehouseId);
            outItem.setProductId(item.getProductId());
            outItem.setProductUnitId(item.getProductUnitId());
            outItem.setProductPrice(item.getProductPrice());
            outItem.setCount(remain);
            outItem.setTaxPercent(item.getTaxPercent());
            outItems.add(outItem);
        }
        reqVO.setItems(outItems);
        Long outId = saleOutService.createSaleOut(reqVO);
        saleOutService.updateSaleOutStatus(outId, ErpAuditStatus.APPROVE.getStatus());
        return outId;
    }

    private Map<Long, BigDecimal> snapshotCount(List<ErpSaleOrderItemDO> saleItems, Long warehouseId) {
        Map<Long, BigDecimal> snap = new HashMap<>();
        for (ErpSaleOrderItemDO item : saleItems) {
            if (snap.containsKey(item.getProductId())) {
                continue;
            }
            snap.put(item.getProductId(), countOf(item.getProductId(), warehouseId));
        }
        return snap;
    }

    private void assertCountUnchanged(Map<Long, BigDecimal> snap, Long warehouseId) {
        snap.forEach((productId, before) -> {
            BigDecimal after = countOf(productId, warehouseId);
            if (nvl(before).compareTo(nvl(after)) != 0) {
                String name = productService.getProduct(productId) != null
                        ? productService.getProduct(productId).getName() : String.valueOf(productId);
                throw exception(DROPSHIP_POST_STOCK_CHANGED, name, before, after);
            }
        });
    }

    private BigDecimal countOf(Long productId, Long warehouseId) {
        ErpStockDO stock = stockService.getStock(productId, warehouseId);
        return stock == null ? BigDecimal.ZERO : nvl(stock.getCount());
    }

}
