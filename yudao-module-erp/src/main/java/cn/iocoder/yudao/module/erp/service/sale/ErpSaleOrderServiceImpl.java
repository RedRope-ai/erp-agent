package cn.iocoder.yudao.module.erp.service.sale;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.number.MoneyUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.order.ErpSaleOrderPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.order.ErpSaleOrderSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.order.ErpPurchaseOrderSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseOrderMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierProductMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.dal.redis.no.ErpNoRedisDAO;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.common.ErpBusinessModeEnum;
import cn.iocoder.yudao.module.erp.service.purchase.ErpPurchaseOrderService;
import cn.iocoder.yudao.module.erp.service.finance.ErpAccountService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpBizNoDuplicateService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockPeriodCloseService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockService;
import cn.iocoder.yudao.module.erp.service.stock.ErpWarehouseService;
import cn.iocoder.yudao.module.erp.service.stock.util.ErpOrderQtyUtils;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.*;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;

// TODO 芋艿：记录操作日志

/**
 * ERP 销售订单 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ErpSaleOrderServiceImpl implements ErpSaleOrderService {

    @Resource
    private ErpSaleOrderMapper saleOrderMapper;
    @Resource
    private ErpSaleOrderItemMapper saleOrderItemMapper;
    @Resource
    private ErpSaleOutMapper saleOutMapper;

    @Resource
    private ErpNoRedisDAO noRedisDAO;

    @Resource
    private ErpProductService productService;
    @Resource
    private ErpCustomerService customerService;
    @Resource
    private ErpAccountService accountService;

    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private ErpStockService stockService;
    @Resource
    private ErpWarehouseService warehouseService;
    @Resource
    private ErpStockPeriodCloseService periodCloseService;
    @Resource
    private ErpBizNoDuplicateService bizNoDuplicateService;
    @Resource
    private ErpOrderMilestoneService milestoneService;
    @Resource
    private ErpPurchaseOrderMapper purchaseOrderMapper;
    @Resource
    private ErpPurchaseOrderService purchaseOrderService;
    @Resource
    private ErpSupplierProductMapper supplierProductMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSaleOrder(ErpSaleOrderSaveReqVO createReqVO) {
        // 1.1 校验订单项的有效性
        List<ErpSaleOrderItemDO> saleOrderItems = validateSaleOrderItems(
                createReqVO.getBusinessMode(), createReqVO.getItems());
        // 1.2 校验客户
        customerService.validateCustomer(createReqVO.getCustomerId());
        // 1.3 校验结算账户。直运保存时必填；存在则必须启用。
        validateSaleOrderAccount(createReqVO.getBusinessMode(), createReqVO.getAccountId());
        // 1.4 校验销售人员
        if (createReqVO.getSaleUserId() != null) {
            adminUserApi.validateUser(createReqVO.getSaleUserId());
        }
        periodCloseService.validateBizTimeOpen(createReqVO.getOrderTime());
        // 1.5 生成订单号，并校验唯一性
        String no = noRedisDAO.generate(ErpNoRedisDAO.SALE_ORDER_NO_PREFIX, n -> saleOrderMapper.selectByNo(n) != null);
        if (saleOrderMapper.selectByNo(no) != null) {
            throw exception(SALE_ORDER_NO_EXISTS);
        }

        // 2.1 插入订单
        ErpSaleOrderDO saleOrder = BeanUtils.toBean(createReqVO, ErpSaleOrderDO.class, in -> in
                .setNo(no).setStatus(ErpAuditStatus.PROCESS.getStatus()));
        if (saleOrder.getBusinessMode() == null) {
            saleOrder.setBusinessMode(ErpBusinessModeEnum.NORMAL.getMode());
        }
        calculateTotalPrice(saleOrder, saleOrderItems);
        fillDepositPrice(saleOrder);
        saleOrderMapper.insert(saleOrder);
        // 2.2 插入订单项
        saleOrderItems.forEach(o -> o.setOrderId(saleOrder.getId()));
        saleOrderItemMapper.insertBatch(saleOrderItems);
        return saleOrder.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSaleOrder(ErpSaleOrderSaveReqVO updateReqVO) {
        // 1.1 校验存在
        ErpSaleOrderDO saleOrder = validateSaleOrderExists(updateReqVO.getId());
        if (ErpAuditStatus.APPROVE.getStatus().equals(saleOrder.getStatus())) {
            throw exception(SALE_ORDER_UPDATE_FAIL_APPROVE, saleOrder.getNo());
        }
        periodCloseService.validateBizTimeOpen(saleOrder.getOrderTime());
        periodCloseService.validateBizTimeOpen(updateReqVO.getOrderTime());
        // 1.2 校验客户
        customerService.validateCustomer(updateReqVO.getCustomerId());
        // 1.3 校验结算账户。直运保存时必填；存在则必须启用。
        validateSaleOrderAccount(updateReqVO.getBusinessMode(), updateReqVO.getAccountId());
        // 1.4 校验销售人员
        if (updateReqVO.getSaleUserId() != null) {
            adminUserApi.validateUser(updateReqVO.getSaleUserId());
        }
        // 1.5 校验订单项的有效性
        List<ErpSaleOrderItemDO> saleOrderItems = validateSaleOrderItems(
                updateReqVO.getBusinessMode(), updateReqVO.getItems());

        // 2.1 更新订单
        ErpSaleOrderDO updateObj = BeanUtils.toBean(updateReqVO, ErpSaleOrderDO.class);
        calculateTotalPrice(updateObj, saleOrderItems);
        fillDepositPrice(updateObj);
        saleOrderMapper.updateById(updateObj);
        // 2.2 更新订单项
        updateSaleOrderItemList(updateReqVO.getId(), saleOrderItems);
    }

    private void calculateTotalPrice(ErpSaleOrderDO saleOrder, List<ErpSaleOrderItemDO> saleOrderItems) {
        saleOrder.setTotalCount(getSumValue(saleOrderItems, ErpSaleOrderItemDO::getCount, BigDecimal::add));
        saleOrder.setTotalProductPrice(getSumValue(saleOrderItems, ErpSaleOrderItemDO::getTotalPrice, BigDecimal::add, BigDecimal.ZERO));
        saleOrder.setTotalTaxPrice(getSumValue(saleOrderItems, ErpSaleOrderItemDO::getTaxPrice, BigDecimal::add, BigDecimal.ZERO));
        saleOrder.setTotalPrice(saleOrder.getTotalProductPrice().add(saleOrder.getTotalTaxPrice()));
        // 计算优惠价格
        if (saleOrder.getDiscountPercent() == null) {
            saleOrder.setDiscountPercent(BigDecimal.ZERO);
        }
        saleOrder.setDiscountPrice(MoneyUtils.priceMultiplyPercent(saleOrder.getTotalPrice(), saleOrder.getDiscountPercent()));
        saleOrder.setTotalPrice(saleOrder.getTotalPrice().subtract(saleOrder.getDiscountPrice()));
    }

    private void fillDepositPrice(ErpSaleOrderDO saleOrder) {
        if (saleOrder.getDepositRatio() == null || saleOrder.getTotalPrice() == null) {
            return;
        }
        if (saleOrder.getDepositPrice() != null && saleOrder.getDepositPrice().compareTo(BigDecimal.ZERO) > 0) {
            return;
        }
        saleOrder.setDepositPrice(MoneyUtils.priceMultiplyPercent(saleOrder.getTotalPrice(), saleOrder.getDepositRatio()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSaleOrderStatus(Long id, Integer status) {
        boolean approve = ErpAuditStatus.APPROVE.getStatus().equals(status);
        // 1.1 校验存在
        ErpSaleOrderDO saleOrder = validateSaleOrderExists(id);
        // 1.2 校验状态
        if (saleOrder.getStatus().equals(status)) {
            throw exception(approve ? SALE_ORDER_APPROVE_FAIL : SALE_ORDER_PROCESS_FAIL);
        }
        periodCloseService.validateBizTimeOpen(saleOrder.getOrderTime());
        // 1.2.1 直运审批前必须已选启用中的结算账户，避免过账才失败
        if (approve && ErpBusinessModeEnum.isDropship(saleOrder.getBusinessMode())) {
            validateDropshipAccountFilled(saleOrder);
        }
        // 1.3 存在销售出库单，无法反审核
        if (!approve && nvl(saleOrder.getOutCount()).compareTo(BigDecimal.ZERO) > 0) {
            throw exception(SALE_ORDER_PROCESS_FAIL_EXISTS_OUT);
        }
        // 1.3.1 已关单无法反审核
        if (!approve && nvl(saleOrder.getClosedCount()).compareTo(BigDecimal.ZERO) > 0) {
            throw exception(SALE_ORDER_PROCESS_FAIL_EXISTS_CLOSE);
        }
        // 1.4 存在销售退货单，无法反审核
        if (!approve && saleOrder.getReturnCount().compareTo(BigDecimal.ZERO) > 0) {
            throw exception(SALE_ORDER_PROCESS_FAIL_EXISTS_RETURN);
        }

        // 2. 更新状态
        int updateCount = saleOrderMapper.updateByIdAndStatus(id, saleOrder.getStatus(),
                new ErpSaleOrderDO().setStatus(status));
        if (updateCount == 0) {
            throw exception(approve ? SALE_ORDER_APPROVE_FAIL : SALE_ORDER_PROCESS_FAIL);
        }

        // 3. 预占 / 释放预占。直运不走预占；历史空仓库行跳过。
        boolean dropship = ErpBusinessModeEnum.isDropship(saleOrder.getBusinessMode());
        if (approve && dropship) {
            milestoneService.initForDropshipSale(id);
        }
        if (dropship) {
            return;
        }
        List<ErpSaleOrderItemDO> items = saleOrderItemMapper.selectListByOrderId(id);
        items.forEach(item -> {
            if (item.getWarehouseId() == null) {
                return;
            }
            BigDecimal remain = ErpOrderQtyUtils.remainOpenSale(item);
            if (remain.compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            if (approve) {
                stockService.reserve(item.getProductId(), item.getWarehouseId(), remain);
            } else {
                stockService.unreserve(item.getProductId(), item.getWarehouseId(), remain);
            }
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> createPurchaseOrders(Long id) {
        ErpSaleOrderDO saleOrder = validateSaleOrder(id);
        if (!ErpBusinessModeEnum.isDropship(saleOrder.getBusinessMode())) {
            throw exception(DROPSHIP_SALE_NOT_DROPSHIP);
        }
        if (Boolean.TRUE.equals(saleOrder.getDropshipPosted())) {
            throw exception(DROPSHIP_ALREADY_POSTED);
        }
        validateDropshipAccountFilled(saleOrder);
        if (CollUtil.isNotEmpty(purchaseOrderMapper.selectListBySaleOrderId(id))) {
            throw exception(DROPSHIP_PURCHASE_ALREADY_CREATED);
        }
        List<ErpSaleOrderItemDO> items = saleOrderItemMapper.selectListByOrderId(id);
        Map<Long, List<ErpSaleOrderItemDO>> grouped = new LinkedHashMap<>();
        for (ErpSaleOrderItemDO item : items) {
            if (item.getSupplierId() == null) {
                throw exception(DROPSHIP_ITEM_SUPPLIER_REQUIRED);
            }
            grouped.computeIfAbsent(item.getSupplierId(), k -> new ArrayList<>()).add(item);
        }
        List<Long> ids = new ArrayList<>();
        for (Map.Entry<Long, List<ErpSaleOrderItemDO>> entry : grouped.entrySet()) {
            ids.add(createFactoryDirectPurchaseOrder(saleOrder, entry.getKey(), entry.getValue()));
        }
        return ids;
    }

    private Long createFactoryDirectPurchaseOrder(ErpSaleOrderDO saleOrder, Long supplierId,
                                                  List<ErpSaleOrderItemDO> saleItems) {
        ErpPurchaseOrderSaveReqVO reqVO = new ErpPurchaseOrderSaveReqVO();
        reqVO.setSupplierId(supplierId);
        reqVO.setAccountId(saleOrder.getAccountId());
        reqVO.setOrderTime(LocalDateTime.now());
        reqVO.setDiscountPercent(BigDecimal.ZERO);
        reqVO.setRemark("工厂直发，来源销售订单 " + saleOrder.getNo());
        reqVO.setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode());
        reqVO.setSaleOrderId(saleOrder.getId());
        reqVO.setFactoryDirect(true);
        reqVO.setDropshipLocked(true);
        List<ErpPurchaseOrderSaveReqVO.Item> poItems = new ArrayList<>();
        for (ErpSaleOrderItemDO saleItem : saleItems) {
            ErpProductDO product = productService.getProduct(saleItem.getProductId());
            ErpPurchaseOrderSaveReqVO.Item poItem = new ErpPurchaseOrderSaveReqVO.Item();
            poItem.setSaleOrderItemId(saleItem.getId());
            poItem.setProductId(saleItem.getProductId());
            poItem.setProductUnitId(saleItem.getProductUnitId());
            poItem.setProductPrice(product != null && product.getPurchasePrice() != null
                    ? product.getPurchasePrice() : BigDecimal.ZERO);
            poItem.setCount(saleItem.getCount());
            poItem.setTaxPercent(saleItem.getTaxPercent());
            poItems.add(poItem);
        }
        reqVO.setItems(poItems);
        return purchaseOrderService.createPurchaseOrder(reqVO);
    }

    @Override
    public void updateSaleOrderReceiptPrice(Long id, BigDecimal receiptPrice) {
        saleOrderMapper.updateById(new ErpSaleOrderDO().setId(id).setReceiptPrice(nvl(receiptPrice)));
    }

    @Override
    public BigDecimal getApprovedReceiptPrice(Long saleOrderId) {
        return getApprovedReceiptPriceMap(Collections.singleton(saleOrderId))
                .getOrDefault(saleOrderId, BigDecimal.ZERO);
    }

    @Override
    public BigDecimal getUnpaidPrice(Long saleOrderId) {
        ErpSaleOrderDO order = saleOrderMapper.selectById(saleOrderId);
        if (order == null) {
            return BigDecimal.ZERO;
        }
        return nvl(order.getTotalPrice()).subtract(getApprovedReceiptPrice(saleOrderId));
    }

    @Override
    public Map<Long, BigDecimal> getApprovedReceiptPriceMap(Collection<Long> saleOrderIds) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        if (CollUtil.isEmpty(saleOrderIds)) {
            return result;
        }
        List<ErpSaleOrderDO> orders = saleOrderMapper.selectByIds(saleOrderIds);
        List<ErpSaleOutDO> outs = saleOutMapper.selectListByOrderIds(saleOrderIds);
        Map<Long, BigDecimal> outSum = new LinkedHashMap<>();
        for (ErpSaleOutDO out : outs) {
            if (out.getOrderId() == null) {
                continue;
            }
            outSum.merge(out.getOrderId(), nvl(out.getReceiptPrice()), BigDecimal::add);
        }
        for (ErpSaleOrderDO order : orders) {
            result.put(order.getId(), nvl(order.getReceiptPrice()).add(outSum.getOrDefault(order.getId(), BigDecimal.ZERO)));
        }
        return result;
    }

    @Override
    public Map<Long, BigDecimal> getUnpaidPriceMap(Collection<Long> saleOrderIds) {
        Map<Long, BigDecimal> receivedMap = getApprovedReceiptPriceMap(saleOrderIds);
        Map<Long, BigDecimal> unpaidMap = new LinkedHashMap<>();
        if (CollUtil.isEmpty(saleOrderIds)) {
            return unpaidMap;
        }
        List<ErpSaleOrderDO> orders = saleOrderMapper.selectByIds(saleOrderIds);
        for (ErpSaleOrderDO order : orders) {
            unpaidMap.put(order.getId(), nvl(order.getTotalPrice())
                    .subtract(receivedMap.getOrDefault(order.getId(), BigDecimal.ZERO)));
        }
        return unpaidMap;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeSaleOrder(Long id) {
        ErpSaleOrderDO order = validateSaleOrder(id);
        periodCloseService.validateBizTimeOpen(order.getOrderTime());
        validateNoUnapprovedSaleOut(id);
        List<ErpSaleOrderItemDO> items = saleOrderItemMapper.selectListByOrderId(id);
        BigDecimal closedIncrement = BigDecimal.ZERO;
        for (ErpSaleOrderItemDO item : items) {
            closedIncrement = closedIncrement.add(closeSaleOrderItemRemain(item));
        }
        if (closedIncrement.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(SALE_ORDER_CLOSE_FAIL_NO_REMAIN);
        }
        saleOrderMapper.updateById(new ErpSaleOrderDO().setId(id)
                .setClosedCount(nvl(order.getClosedCount()).add(closedIncrement)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeSaleOrderItem(Long id, Long itemId) {
        ErpSaleOrderDO order = validateSaleOrder(id);
        periodCloseService.validateBizTimeOpen(order.getOrderTime());
        validateNoUnapprovedSaleOut(id);
        ErpSaleOrderItemDO item = saleOrderItemMapper.selectById(itemId);
        if (item == null || !id.equals(item.getOrderId())) {
            throw exception(SALE_ORDER_NOT_EXISTS);
        }
        BigDecimal closedIncrement = closeSaleOrderItemRemain(item);
        if (closedIncrement.compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(SALE_ORDER_CLOSE_FAIL_NO_REMAIN);
        }
        saleOrderMapper.updateById(new ErpSaleOrderDO().setId(id)
                .setClosedCount(nvl(order.getClosedCount()).add(closedIncrement)));
    }

    private void validateNoUnapprovedSaleOut(Long orderId) {
        List<ErpSaleOutDO> unapproved = saleOutMapper.selectListByOrderIdAndStatusNot(
                orderId, ErpAuditStatus.APPROVE.getStatus());
        if (CollUtil.isEmpty(unapproved)) {
            return;
        }
        throw exception(SALE_ORDER_CLOSE_FAIL_EXISTS_UNAPPROVED_OUT,
                CollUtil.join(convertList(unapproved, ErpSaleOutDO::getNo), "、"));
    }

    private BigDecimal closeSaleOrderItemRemain(ErpSaleOrderItemDO item) {
        BigDecimal remain = ErpOrderQtyUtils.remainOpenSale(item);
        if (remain.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        if (item.getWarehouseId() != null) {
            stockService.unreserve(item.getProductId(), item.getWarehouseId(), remain);
        }
        saleOrderItemMapper.updateById(new ErpSaleOrderItemDO().setId(item.getId())
                .setClosedCount(nvl(item.getClosedCount()).add(remain)));
        return remain;
    }

    private void validateDropshipSupplierProduct(ErpSaleOrderSaveReqVO.Item item, ErpProductDO product) {
        String productName = product != null && product.getName() != null
                ? product.getName() : String.valueOf(item.getProductId());
        List<ErpSupplierProductDO> relations = supplierProductMapper.selectListByProductId(item.getProductId());
        java.util.Set<Long> factories = convertSet(relations, ErpSupplierProductDO::getSupplierId);
        if (CollUtil.isEmpty(factories)) {
            throw exception(DROPSHIP_ITEM_SUPPLIER_PRODUCT_EMPTY, productName);
        }
        if (!factories.contains(item.getSupplierId())) {
            throw exception(DROPSHIP_ITEM_SUPPLIER_PRODUCT_MISMATCH, productName);
        }
    }

    private List<ErpSaleOrderItemDO> validateSaleOrderItems(Integer businessMode,
                                                            List<ErpSaleOrderSaveReqVO.Item> list) {
        boolean dropship = ErpBusinessModeEnum.isDropship(businessMode);
        list.forEach(item -> {
            if (dropship) {
                if (item.getWarehouseId() != null) {
                    throw exception(DROPSHIP_WAREHOUSE_FORBIDDEN_ON_ORDER);
                }
                if (item.getSupplierId() == null) {
                    throw exception(DROPSHIP_ITEM_SUPPLIER_REQUIRED);
                }
            } else if (item.getWarehouseId() == null) {
                throw exception(SALE_ORDER_ITEM_WAREHOUSE_REQUIRED);
            }
        });
        java.util.Set<Long> warehouseIds = convertSet(list, ErpSaleOrderSaveReqVO.Item::getWarehouseId);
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
                convertSet(list, ErpSaleOrderSaveReqVO.Item::getProductId));
        Map<Long, ErpProductDO> productMap = convertMap(productList, ErpProductDO::getId);
        if (dropship) {
            list.forEach(item -> validateDropshipSupplierProduct(item, productMap.get(item.getProductId())));
        }
        // 2. 转化为 ErpSaleOrderItemDO 列表
        return convertList(list, o -> BeanUtils.toBean(o, ErpSaleOrderItemDO.class, item -> {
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

    private void updateSaleOrderItemList(Long id, List<ErpSaleOrderItemDO> newList) {
        // 第一步，对比新老数据，获得添加、修改、删除的列表
        List<ErpSaleOrderItemDO> oldList = saleOrderItemMapper.selectListByOrderId(id);
        List<List<ErpSaleOrderItemDO>> diffList = diffList(oldList, newList, // id 不同，就认为是不同的记录
                (oldVal, newVal) -> oldVal.getId().equals(newVal.getId()));

        // 第二步，批量添加、修改、删除
        if (CollUtil.isNotEmpty(diffList.get(0))) {
            diffList.get(0).forEach(o -> o.setOrderId(id));
            saleOrderItemMapper.insertBatch(diffList.get(0));
        }
        if (CollUtil.isNotEmpty(diffList.get(1))) {
            saleOrderItemMapper.updateBatch(diffList.get(1));
        }
        if (CollUtil.isNotEmpty(diffList.get(2))) {
            saleOrderItemMapper.deleteByIds(convertList(diffList.get(2), ErpSaleOrderItemDO::getId));
        }
    }

    @Override
    public void updateSaleOrderOutCount(Long id, Map<Long, BigDecimal> outCountMap) {
        List<ErpSaleOrderItemDO> orderItems = saleOrderItemMapper.selectListByOrderId(id);
        // 1. 更新每个销售订单项
        orderItems.forEach(item -> {
            BigDecimal outCount = outCountMap.getOrDefault(item.getId(), BigDecimal.ZERO);
            if (item.getOutCount().compareTo(outCount) == 0) {
                return;
            }
            BigDecimal maxAllow = ErpOrderQtyUtils.maxAllowOut(item);
            if (outCount.compareTo(maxAllow) > 0) {
                throw exception(SALE_ORDER_ITEM_OUT_FAIL_PRODUCT_EXCEED,
                        productService.getProduct(item.getProductId()).getName(), maxAllow);
            }
            saleOrderItemMapper.updateById(new ErpSaleOrderItemDO().setId(item.getId()).setOutCount(outCount));
        });
        // 2. 更新销售订单
        BigDecimal totalOutCount = getSumValue(outCountMap.values(), value -> value, BigDecimal::add, BigDecimal.ZERO);
        saleOrderMapper.updateById(new ErpSaleOrderDO().setId(id).setOutCount(totalOutCount));
    }

    @Override
    public void updateSaleOrderReturnCount(Long orderId, Map<Long, BigDecimal> returnCountMap) {
        List<ErpSaleOrderItemDO> orderItems = saleOrderItemMapper.selectListByOrderId(orderId);
        // 1. 更新每个销售订单项
        orderItems.forEach(item -> {
            BigDecimal returnCount = returnCountMap.getOrDefault(item.getId(), BigDecimal.ZERO);
            if (item.getReturnCount().compareTo(returnCount) == 0) {
                return;
            }
            if (returnCount.compareTo(item.getOutCount()) > 0) {
                throw exception(SALE_ORDER_ITEM_RETURN_FAIL_OUT_EXCEED,
                        productService.getProduct(item.getProductId()).getName(), item.getOutCount());
            }
            saleOrderItemMapper.updateById(new ErpSaleOrderItemDO().setId(item.getId()).setReturnCount(returnCount));
        });
        // 2. 更新销售订单
        BigDecimal totalReturnCount = getSumValue(returnCountMap.values(), value -> value, BigDecimal::add, BigDecimal.ZERO);
        saleOrderMapper.updateById(new ErpSaleOrderDO().setId(orderId).setReturnCount(totalReturnCount));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSaleOrder(List<Long> ids) {
        // 1. 校验不处于已审批
        List<ErpSaleOrderDO> saleOrders = saleOrderMapper.selectByIds(ids);
        if (CollUtil.isEmpty(saleOrders)) {
            return;
        }
        saleOrders.forEach(saleOrder -> {
            if (ErpAuditStatus.APPROVE.getStatus().equals(saleOrder.getStatus())) {
                throw exception(SALE_ORDER_DELETE_FAIL_APPROVE, saleOrder.getNo());
            }
            periodCloseService.validateBizTimeOpen(saleOrder.getOrderTime());
        });

        // 2. 遍历删除，并记录操作日志
        saleOrders.forEach(saleOrder -> {
            // 2.1 删除订单
            bizNoDuplicateService.releaseDeletedNo(ErpBizNoDuplicateService.SALE_ORDER,
                    saleOrder.getNo(), saleOrder.getId());
            saleOrderMapper.deleteById(saleOrder.getId());
            // 2.2 删除订单项
            saleOrderItemMapper.deleteByOrderId(saleOrder.getId());
        });
    }

    private ErpSaleOrderDO validateSaleOrderExists(Long id) {
        ErpSaleOrderDO saleOrder = saleOrderMapper.selectById(id);
        if (saleOrder == null) {
            throw exception(SALE_ORDER_NOT_EXISTS);
        }
        return saleOrder;
    }

    /**
     * 保存时校验结算账户。直运必填；填写了则必须存在且启用。
     */
    private void validateSaleOrderAccount(Integer businessMode, Long accountId) {
        if (ErpBusinessModeEnum.isDropship(businessMode) && accountId == null) {
            throw exception(SALE_ORDER_ACCOUNT_REQUIRED);
        }
        if (accountId != null) {
            accountService.validateAccount(accountId);
        }
    }

    /**
     * 审批 / 生成采购 / 过账：老单未填账户给出可读原因，已填则校验存在且启用。
     */
    private void validateDropshipAccountFilled(ErpSaleOrderDO saleOrder) {
        if (saleOrder.getAccountId() == null) {
            throw exception(DROPSHIP_SALE_ACCOUNT_REQUIRED);
        }
        accountService.validateAccount(saleOrder.getAccountId());
    }

    @Override
    public ErpSaleOrderDO getSaleOrder(Long id) {
        return saleOrderMapper.selectById(id);
    }

    @Override
    public ErpSaleOrderDO validateSaleOrder(Long id) {
        ErpSaleOrderDO saleOrder = validateSaleOrderExists(id);
        if (ObjectUtil.notEqual(saleOrder.getStatus(), ErpAuditStatus.APPROVE.getStatus())) {
            throw exception(SALE_ORDER_NOT_APPROVE);
        }
        return saleOrder;
    }

    @Override
    public PageResult<ErpSaleOrderDO> getSaleOrderPage(ErpSaleOrderPageReqVO pageReqVO) {
        return saleOrderMapper.selectPage(pageReqVO);
    }

    // ==================== 订单项 ====================

    @Override
    public List<ErpSaleOrderItemDO> getSaleOrderItemListByOrderId(Long orderId) {
        return saleOrderItemMapper.selectListByOrderId(orderId);
    }

    @Override
    public List<ErpSaleOrderItemDO> getSaleOrderItemListByOrderIds(Collection<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return Collections.emptyList();
        }
        return saleOrderItemMapper.selectListByOrderIds(orderIds);
    }

    @Override
    public Long getSaleOrderItemCountByProductId(Long productId) {
        return saleOrderItemMapper.selectCount(ErpSaleOrderItemDO::getProductId, productId);
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

}
