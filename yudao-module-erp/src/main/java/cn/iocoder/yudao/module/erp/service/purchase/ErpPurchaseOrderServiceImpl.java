package cn.iocoder.yudao.module.erp.service.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.number.MoneyUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.order.ErpPurchaseOrderPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.order.ErpPurchaseOrderSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderMapper;
import cn.iocoder.yudao.module.erp.enums.common.ErpBusinessModeEnum;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseOrderItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseOrderMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierProductMapper;
import cn.iocoder.yudao.module.erp.dal.redis.no.ErpNoRedisDAO;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.service.finance.ErpAccountService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpBizNoDuplicateService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockPeriodCloseService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockService;
import cn.iocoder.yudao.module.erp.service.stock.ErpWarehouseService;
import cn.iocoder.yudao.module.erp.service.stock.util.ErpOrderQtyUtils;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.*;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;

// TODO 芋艿：记录操作日志

/**
 * ERP 采购订单 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ErpPurchaseOrderServiceImpl implements ErpPurchaseOrderService {

    @Resource
    private ErpPurchaseOrderMapper purchaseOrderMapper;
    @Resource
    private ErpPurchaseOrderItemMapper purchaseOrderItemMapper;
    @Resource
    private ErpPurchaseInMapper purchaseInMapper;

    @Resource
    private ErpNoRedisDAO noRedisDAO;

    @Resource
    private ErpProductService productService;
    @Resource
    private ErpSupplierService supplierService;
    @Resource
    private ErpAccountService accountService;
    @Resource
    private ErpStockService stockService;
    @Resource
    private ErpWarehouseService warehouseService;
    @Resource
    private ErpSupplierProductMapper supplierProductMapper;
    @Resource
    private ErpStockPeriodCloseService periodCloseService;
    @Resource
    private ErpBizNoDuplicateService bizNoDuplicateService;
    @Resource
    private ErpSaleOrderMapper saleOrderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createPurchaseOrder(ErpPurchaseOrderSaveReqVO createReqVO) {
        // 1.1 校验订单项的有效性
        List<ErpPurchaseOrderItemDO> purchaseOrderItems = validatePurchaseOrderItems(
                createReqVO.getBusinessMode(), createReqVO.getItems());
        // 1.2 校验供应商
        supplierService.validateSupplier(createReqVO.getSupplierId());
        validateSupplierProducts(createReqVO.getSupplierId(), createReqVO.getItems());
        periodCloseService.validateBizTimeOpen(createReqVO.getOrderTime());
        // 1.3 校验结算账户
        if (createReqVO.getAccountId() != null) {
            accountService.validateAccount(createReqVO.getAccountId());
        }
        // 1.4 生成订单号，并校验唯一性
        String no = noRedisDAO.generate(ErpNoRedisDAO.PURCHASE_ORDER_NO_PREFIX, n -> purchaseOrderMapper.selectByNo(n) != null);
        if (purchaseOrderMapper.selectByNo(no) != null) {
            throw exception(PURCHASE_ORDER_NO_EXISTS);
        }

        // 2.1 插入订单
        ErpPurchaseOrderDO purchaseOrder = BeanUtils.toBean(createReqVO, ErpPurchaseOrderDO.class, in -> in
                .setNo(no).setStatus(ErpAuditStatus.PROCESS.getStatus()));
        if (purchaseOrder.getBusinessMode() == null) {
            purchaseOrder.setBusinessMode(ErpBusinessModeEnum.NORMAL.getMode());
        }
        calculateTotalPrice(purchaseOrder, purchaseOrderItems);
        purchaseOrderMapper.insert(purchaseOrder);
        // 2.2 插入订单项
        purchaseOrderItems.forEach(o -> o.setOrderId(purchaseOrder.getId()));
        purchaseOrderItemMapper.insertBatch(purchaseOrderItems);
        return purchaseOrder.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseOrder(ErpPurchaseOrderSaveReqVO updateReqVO) {
        // 1.1 校验存在
        ErpPurchaseOrderDO purchaseOrder = validatePurchaseOrderExists(updateReqVO.getId());
        if (ErpAuditStatus.APPROVE.getStatus().equals(purchaseOrder.getStatus())) {
            throw exception(PURCHASE_ORDER_UPDATE_FAIL_APPROVE, purchaseOrder.getNo());
        }
        periodCloseService.validateBizTimeOpen(purchaseOrder.getOrderTime());
        periodCloseService.validateBizTimeOpen(updateReqVO.getOrderTime());
        // 1.2 校验供应商
        supplierService.validateSupplier(updateReqVO.getSupplierId());
        // 1.3 校验结算账户
        if (updateReqVO.getAccountId() != null) {
            accountService.validateAccount(updateReqVO.getAccountId());
        }
        // 1.4 校验订单项的有效性
        if (Boolean.TRUE.equals(purchaseOrder.getDropshipLocked())) {
            validateDropshipLockedItems(purchaseOrder.getId(), updateReqVO.getItems());
        }
        List<ErpPurchaseOrderItemDO> purchaseOrderItems = validatePurchaseOrderItems(
                updateReqVO.getBusinessMode() != null ? updateReqVO.getBusinessMode() : purchaseOrder.getBusinessMode(),
                updateReqVO.getItems());
        validateSupplierProducts(updateReqVO.getSupplierId(), updateReqVO.getItems());

        // 2.1 更新订单
        ErpPurchaseOrderDO updateObj = BeanUtils.toBean(updateReqVO, ErpPurchaseOrderDO.class);
        calculateTotalPrice(updateObj, purchaseOrderItems);
        purchaseOrderMapper.updateById(updateObj);
        // 2.2 更新订单项
        updatePurchaseOrderItemList(updateReqVO.getId(), purchaseOrderItems);
    }

    private void calculateTotalPrice(ErpPurchaseOrderDO purchaseOrder, List<ErpPurchaseOrderItemDO> purchaseOrderItems) {
        purchaseOrder.setTotalCount(getSumValue(purchaseOrderItems, ErpPurchaseOrderItemDO::getCount, BigDecimal::add));
        purchaseOrder.setTotalProductPrice(getSumValue(purchaseOrderItems, ErpPurchaseOrderItemDO::getTotalPrice, BigDecimal::add, BigDecimal.ZERO));
        purchaseOrder.setTotalTaxPrice(getSumValue(purchaseOrderItems, ErpPurchaseOrderItemDO::getTaxPrice, BigDecimal::add, BigDecimal.ZERO));
        purchaseOrder.setTotalPrice(purchaseOrder.getTotalProductPrice().add(purchaseOrder.getTotalTaxPrice()));
        // 计算优惠价格
        if (purchaseOrder.getDiscountPercent() == null) {
            purchaseOrder.setDiscountPercent(BigDecimal.ZERO);
        }
        purchaseOrder.setDiscountPrice(MoneyUtils.priceMultiplyPercent(purchaseOrder.getTotalPrice(), purchaseOrder.getDiscountPercent()));
        purchaseOrder.setTotalPrice(purchaseOrder.getTotalPrice().subtract(purchaseOrder.getDiscountPrice()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseOrderStatus(Long id, Integer status) {
        boolean approve = ErpAuditStatus.APPROVE.getStatus().equals(status);
        // 1.1 校验存在
        ErpPurchaseOrderDO purchaseOrder = validatePurchaseOrderExists(id);
        // 1.2 校验状态
        if (purchaseOrder.getStatus().equals(status)) {
            throw exception(approve ? PURCHASE_ORDER_APPROVE_FAIL : PURCHASE_ORDER_PROCESS_FAIL);
        }
        periodCloseService.validateBizTimeOpen(purchaseOrder.getOrderTime());
        if (!approve && Boolean.TRUE.equals(purchaseOrder.getFactoryDirect())
                && purchaseOrder.getSaleOrderId() != null) {
            ErpSaleOrderDO saleOrder = saleOrderMapper.selectById(purchaseOrder.getSaleOrderId());
            if (saleOrder != null && Boolean.TRUE.equals(saleOrder.getDropshipPosted())) {
                throw exception(DROPSHIP_POSTED_CANNOT_UNAPPROVE_PURCHASE);
            }
        }
        // 1.3 存在采购入单，无法反审核
        if (!approve && nvl(purchaseOrder.getInCount()).compareTo(BigDecimal.ZERO) > 0) {
            throw exception(PURCHASE_ORDER_PROCESS_FAIL_EXISTS_IN);
        }
        // 1.3.1 已关单无法反审核
        if (!approve && nvl(purchaseOrder.getClosedCount()).compareTo(BigDecimal.ZERO) > 0) {
            throw exception(PURCHASE_ORDER_PROCESS_FAIL_EXISTS_CLOSE);
        }
        // 1.4 存在采购退货单，无法反审核
        if (!approve && purchaseOrder.getReturnCount().compareTo(BigDecimal.ZERO) > 0) {
            throw exception(PURCHASE_ORDER_PROCESS_FAIL_EXISTS_RETURN);
        }

        // 2. 更新状态
        int updateCount = purchaseOrderMapper.updateByIdAndStatus(id, purchaseOrder.getStatus(),
                new ErpPurchaseOrderDO().setStatus(status));
        if (updateCount == 0) {
            throw exception(approve ? PURCHASE_ORDER_APPROVE_FAIL : PURCHASE_ORDER_PROCESS_FAIL);
        }

        // 3. 在途 / 释放在途。直运跳过；历史空仓库行跳过。
        if (ErpBusinessModeEnum.isDropship(purchaseOrder.getBusinessMode())) {
            return;
        }
        List<ErpPurchaseOrderItemDO> items = purchaseOrderItemMapper.selectListByOrderId(id);
        items.forEach(item -> {
            if (item.getWarehouseId() == null) {
                return;
            }
            BigDecimal remain = ErpOrderQtyUtils.remainOpenPurchase(item);
            if (remain.compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            if (approve) {
                stockService.addInTransit(item.getProductId(), item.getWarehouseId(), remain);
            } else {
                stockService.removeInTransit(item.getProductId(), item.getWarehouseId(), remain);
            }
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closePurchaseOrder(Long id) {
        ErpPurchaseOrderDO order = validatePurchaseOrder(id);
        periodCloseService.validateBizTimeOpen(order.getOrderTime());
        validateNoUnapprovedPurchaseIn(id);
        List<ErpPurchaseOrderItemDO> items = purchaseOrderItemMapper.selectListByOrderId(id);
        BigDecimal closedIncrement = BigDecimal.ZERO;
        for (ErpPurchaseOrderItemDO item : items) {
            closedIncrement = closedIncrement.add(closePurchaseOrderItemRemain(item));
        }
        if (closedIncrement.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PURCHASE_ORDER_CLOSE_FAIL_NO_REMAIN);
        }
        purchaseOrderMapper.updateById(new ErpPurchaseOrderDO().setId(id)
                .setClosedCount(nvl(order.getClosedCount()).add(closedIncrement)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closePurchaseOrderItem(Long id, Long itemId) {
        ErpPurchaseOrderDO order = validatePurchaseOrder(id);
        periodCloseService.validateBizTimeOpen(order.getOrderTime());
        validateNoUnapprovedPurchaseIn(id);
        ErpPurchaseOrderItemDO item = purchaseOrderItemMapper.selectById(itemId);
        if (item == null || !id.equals(item.getOrderId())) {
            throw exception(PURCHASE_ORDER_NOT_EXISTS);
        }
        BigDecimal closedIncrement = closePurchaseOrderItemRemain(item);
        if (closedIncrement.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(PURCHASE_ORDER_CLOSE_FAIL_NO_REMAIN);
        }
        purchaseOrderMapper.updateById(new ErpPurchaseOrderDO().setId(id)
                .setClosedCount(nvl(order.getClosedCount()).add(closedIncrement)));
    }

    private void validateNoUnapprovedPurchaseIn(Long orderId) {
        List<ErpPurchaseInDO> unapproved = purchaseInMapper.selectListByOrderIdAndStatusNot(
                orderId, ErpAuditStatus.APPROVE.getStatus());
        if (CollUtil.isEmpty(unapproved)) {
            return;
        }
        throw exception(PURCHASE_ORDER_CLOSE_FAIL_EXISTS_UNAPPROVED_IN,
                CollUtil.join(convertList(unapproved, ErpPurchaseInDO::getNo), "、"));
    }

    private BigDecimal closePurchaseOrderItemRemain(ErpPurchaseOrderItemDO item) {
        BigDecimal remain = ErpOrderQtyUtils.remainOpenPurchase(item);
        if (remain.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        if (item.getWarehouseId() != null) {
            stockService.removeInTransit(item.getProductId(), item.getWarehouseId(), remain);
        }
        purchaseOrderItemMapper.updateById(new ErpPurchaseOrderItemDO().setId(item.getId())
                .setClosedCount(nvl(item.getClosedCount()).add(remain)));
        return remain;
    }

    private void validateSupplierProducts(Long supplierId, List<ErpPurchaseOrderSaveReqVO.Item> items) {
        if (supplierId == null || CollUtil.isEmpty(items)) {
            return;
        }
        Set<Long> allowed = convertSet(
                supplierProductMapper.selectListBySupplierId(supplierId), ErpSupplierProductDO::getProductId);
        if (CollUtil.isEmpty(allowed)) {
            return; // 未配置供货范围，不限制
        }
        for (ErpPurchaseOrderSaveReqVO.Item item : items) {
            if (!allowed.contains(item.getProductId())) {
                ErpProductDO product = productService.getProduct(item.getProductId());
                throw exception(PURCHASE_ORDER_PRODUCT_NOT_IN_SUPPLIER,
                        product != null ? product.getName() : String.valueOf(item.getProductId()));
            }
        }
    }

    private void validateDropshipLockedItems(Long orderId, List<ErpPurchaseOrderSaveReqVO.Item> newItems) {
        List<ErpPurchaseOrderItemDO> oldItems = purchaseOrderItemMapper.selectListByOrderId(orderId);
        if (oldItems.size() != newItems.size()) {
            throw exception(PURCHASE_ORDER_DROPSHIP_QTY_LOCKED);
        }
        Map<Long, ErpPurchaseOrderItemDO> oldMap = convertMap(oldItems, ErpPurchaseOrderItemDO::getId);
        for (ErpPurchaseOrderSaveReqVO.Item item : newItems) {
            if (item.getId() == null) {
                throw exception(PURCHASE_ORDER_DROPSHIP_QTY_LOCKED);
            }
            ErpPurchaseOrderItemDO old = oldMap.get(item.getId());
            if (old == null
                    || !old.getProductId().equals(item.getProductId())
                    || old.getCount().compareTo(item.getCount()) != 0) {
                throw exception(PURCHASE_ORDER_DROPSHIP_QTY_LOCKED);
            }
        }
    }

    private List<ErpPurchaseOrderItemDO> validatePurchaseOrderItems(Integer businessMode,
                                                                    List<ErpPurchaseOrderSaveReqVO.Item> list) {
        boolean dropship = ErpBusinessModeEnum.isDropship(businessMode);
        list.forEach(item -> {
            if (dropship) {
                if (item.getWarehouseId() != null) {
                    throw exception(DROPSHIP_WAREHOUSE_FORBIDDEN_ON_ORDER);
                }
            } else if (item.getWarehouseId() == null) {
                throw exception(PURCHASE_ORDER_ITEM_WAREHOUSE_REQUIRED);
            }
        });
        java.util.Set<Long> warehouseIds = convertSet(list, ErpPurchaseOrderSaveReqVO.Item::getWarehouseId);
        warehouseIds.remove(null);
        if (CollUtil.isNotEmpty(warehouseIds)) {
            warehouseService.validWarehouseList(warehouseIds);
            for (Long warehouseId : warehouseIds) {
                ErpWarehouseDO warehouse = warehouseService.getWarehouse(warehouseId);
                if (warehouse != null && Boolean.TRUE.equals(warehouse.getDropshipFlag())) {
                    throw exception(WAREHOUSE_DROPSHIP_FORBIDDEN_ON_NORMAL_ORDER);
                }
            }
        }
        List<ErpProductDO> productList = productService.validProductList(
                convertSet(list, ErpPurchaseOrderSaveReqVO.Item::getProductId));
        Map<Long, ErpProductDO> productMap = convertMap(productList, ErpProductDO::getId);
        // 2. 转化为 ErpPurchaseOrderItemDO 列表
        return convertList(list, o -> BeanUtils.toBean(o, ErpPurchaseOrderItemDO.class, item -> {
            item.setProductUnitId(productMap.get(item.getProductId()).getUnitId());
            item.setTotalPrice(MoneyUtils.priceMultiply(item.getProductPrice(), item.getCount()));
            if (item.getTotalPrice() == null) {
                return;
            }
            if (item.getTaxPercent() != null) {
                item.setTaxPrice(MoneyUtils.priceMultiplyPercent(item.getTotalPrice(), item.getTaxPercent()));
            }
        }));
    }

    private void updatePurchaseOrderItemList(Long id, List<ErpPurchaseOrderItemDO> newList) {
        // 第一步，对比新老数据，获得添加、修改、删除的列表
        List<ErpPurchaseOrderItemDO> oldList = purchaseOrderItemMapper.selectListByOrderId(id);
        List<List<ErpPurchaseOrderItemDO>> diffList = diffList(oldList, newList, // id 不同，就认为是不同的记录
                (oldVal, newVal) -> oldVal.getId().equals(newVal.getId()));

        // 第二步，批量添加、修改、删除
        if (CollUtil.isNotEmpty(diffList.get(0))) {
            diffList.get(0).forEach(o -> o.setOrderId(id));
            purchaseOrderItemMapper.insertBatch(diffList.get(0));
        }
        if (CollUtil.isNotEmpty(diffList.get(1))) {
            purchaseOrderItemMapper.updateBatch(diffList.get(1));
        }
        if (CollUtil.isNotEmpty(diffList.get(2))) {
            purchaseOrderItemMapper.deleteByIds(convertList(diffList.get(2), ErpPurchaseOrderItemDO::getId));
        }
    }

    @Override
    public void updatePurchaseOrderInCount(Long id, Map<Long, BigDecimal> inCountMap) {
        List<ErpPurchaseOrderItemDO> orderItems = purchaseOrderItemMapper.selectListByOrderId(id);
        // 1. 更新每个采购订单项
        orderItems.forEach(item -> {
            BigDecimal inCount = inCountMap.getOrDefault(item.getId(), BigDecimal.ZERO);
            if (item.getInCount().compareTo(inCount) == 0) {
                return;
            }
            BigDecimal maxAllow = ErpOrderQtyUtils.maxAllowIn(item);
            if (inCount.compareTo(maxAllow) > 0) {
                throw exception(PURCHASE_ORDER_ITEM_IN_FAIL_PRODUCT_EXCEED,
                        productService.getProduct(item.getProductId()).getName(), maxAllow);
            }
            purchaseOrderItemMapper.updateById(new ErpPurchaseOrderItemDO().setId(item.getId()).setInCount(inCount));
        });
        // 2. 更新采购订单
        BigDecimal totalInCount = getSumValue(inCountMap.values(), value -> value, BigDecimal::add, BigDecimal.ZERO);
        purchaseOrderMapper.updateById(new ErpPurchaseOrderDO().setId(id).setInCount(totalInCount));
    }

    @Override
    public void updatePurchaseOrderReturnCount(Long orderId, Map<Long, BigDecimal> returnCountMap) {
        List<ErpPurchaseOrderItemDO> orderItems = purchaseOrderItemMapper.selectListByOrderId(orderId);
        // 1. 更新每个采购订单项
        orderItems.forEach(item -> {
            BigDecimal returnCount = returnCountMap.getOrDefault(item.getId(), BigDecimal.ZERO);
            if (item.getReturnCount().compareTo(returnCount) == 0) {
                return;
            }
            if (returnCount.compareTo(item.getInCount()) > 0) {
                throw exception(PURCHASE_ORDER_ITEM_RETURN_FAIL_IN_EXCEED,
                        productService.getProduct(item.getProductId()).getName(), item.getInCount());
            }
            purchaseOrderItemMapper.updateById(new ErpPurchaseOrderItemDO().setId(item.getId()).setReturnCount(returnCount));
        });
        // 2. 更新采购订单
        BigDecimal totalReturnCount = getSumValue(returnCountMap.values(), value -> value, BigDecimal::add, BigDecimal.ZERO);
        purchaseOrderMapper.updateById(new ErpPurchaseOrderDO().setId(orderId).setReturnCount(totalReturnCount));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePurchaseOrder(List<Long> ids) {
        // 1. 校验不处于已审批
        List<ErpPurchaseOrderDO> purchaseOrders = purchaseOrderMapper.selectByIds(ids);
        if (CollUtil.isEmpty(purchaseOrders)) {
            return;
        }
        purchaseOrders.forEach(purchaseOrder -> {
            if (ErpAuditStatus.APPROVE.getStatus().equals(purchaseOrder.getStatus())) {
                throw exception(PURCHASE_ORDER_DELETE_FAIL_APPROVE, purchaseOrder.getNo());
            }
            periodCloseService.validateBizTimeOpen(purchaseOrder.getOrderTime());
        });

        // 2. 遍历删除，并记录操作日志
        purchaseOrders.forEach(purchaseOrder -> {
            // 2.1 删除订单
            bizNoDuplicateService.releaseDeletedNo(ErpBizNoDuplicateService.PURCHASE_ORDER,
                    purchaseOrder.getNo(), purchaseOrder.getId());
            purchaseOrderMapper.deleteById(purchaseOrder.getId());
            // 2.2 删除订单项
            purchaseOrderItemMapper.deleteByOrderId(purchaseOrder.getId());
        });
    }

    private ErpPurchaseOrderDO validatePurchaseOrderExists(Long id) {
        ErpPurchaseOrderDO purchaseOrder = purchaseOrderMapper.selectById(id);
        if (purchaseOrder == null) {
            throw exception(PURCHASE_ORDER_NOT_EXISTS);
        }
        return purchaseOrder;
    }

    @Override
    public void updatePurchaseOrderPaymentPrice(Long id, BigDecimal paymentPrice) {
        purchaseOrderMapper.updateById(new ErpPurchaseOrderDO().setId(id)
                .setPaymentPrice(nvl(paymentPrice)));
    }

    @Override
    public ErpPurchaseOrderDO getPurchaseOrder(Long id) {
        return purchaseOrderMapper.selectById(id);
    }

    @Override
    public ErpPurchaseOrderDO validatePurchaseOrder(Long id) {
        ErpPurchaseOrderDO purchaseOrder = validatePurchaseOrderExists(id);
        if (ObjectUtil.notEqual(purchaseOrder.getStatus(), ErpAuditStatus.APPROVE.getStatus())) {
            throw exception(PURCHASE_ORDER_NOT_APPROVE);
        }
        return purchaseOrder;
    }

    @Override
    public PageResult<ErpPurchaseOrderDO> getPurchaseOrderPage(ErpPurchaseOrderPageReqVO pageReqVO) {
        return purchaseOrderMapper.selectPage(pageReqVO);
    }

    // ==================== 订单项 ====================

    @Override
    public List<ErpPurchaseOrderItemDO> getPurchaseOrderItemListByOrderId(Long orderId) {
        return purchaseOrderItemMapper.selectListByOrderId(orderId);
    }

    @Override
    public List<ErpPurchaseOrderItemDO> getPurchaseOrderItemListByOrderIds(Collection<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return Collections.emptyList();
        }
        return purchaseOrderItemMapper.selectListByOrderIds(orderIds);
    }

    @Override
    public Long getPurchaseOrderItemCountByProductId(Long productId) {
        return purchaseOrderItemMapper.selectCount(ErpPurchaseOrderItemDO::getProductId, productId);
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

}
