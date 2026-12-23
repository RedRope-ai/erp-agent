package cn.iocoder.yudao.module.erp.service.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.number.MoneyUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.in.ErpPurchaseInPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.in.ErpPurchaseInSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseReturnDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnMapper;
import cn.iocoder.yudao.module.erp.dal.redis.no.ErpNoRedisDAO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.common.ErpBusinessModeEnum;
import cn.iocoder.yudao.module.erp.enums.stock.ErpCostAllocateTypeEnum;
import cn.iocoder.yudao.module.erp.enums.stock.ErpStockRecordBizTypeEnum;
import cn.iocoder.yudao.module.erp.service.finance.ErpAccountService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpBizNoDuplicateService;
import cn.iocoder.yudao.module.erp.service.stock.ErpSerialNumberService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockBatchService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockPeriodCloseService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockRecordService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockService;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockBatchAllocation;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockCostSnapshot;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockRecordCreateReqBO;
import cn.iocoder.yudao.module.erp.service.stock.util.ErpOrderQtyUtils;
import cn.iocoder.yudao.module.erp.service.stock.util.ErpPurchaseCostAllocator;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.util.ErpNumberUtils.amount;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.*;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;

// TODO 芋艿：记录操作日志

/**
 * ERP 采购入库 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ErpPurchaseInServiceImpl implements ErpPurchaseInService {

    @Resource
    private ErpPurchaseInMapper purchaseInMapper;
    @Resource
    private ErpPurchaseInItemMapper purchaseInItemMapper;
    @Resource
    private ErpPurchaseReturnMapper purchaseReturnMapper;
    @Resource
    private ErpPurchaseReturnItemMapper purchaseReturnItemMapper;

    @Resource
    private ErpNoRedisDAO noRedisDAO;

    @Resource
    private ErpProductService productService;
    @Resource
    @Lazy // 延迟加载，避免循环依赖
    private ErpPurchaseOrderService purchaseOrderService;
    @Resource
    private ErpAccountService accountService;
    @Resource
    private ErpStockRecordService stockRecordService;
    @Resource
    private ErpStockService stockService;
    @Resource
    private ErpStockBatchService stockBatchService;
    @Resource
    private ErpSerialNumberService serialNumberService;
    @Resource
    private ErpStockPeriodCloseService periodCloseService;
    @Resource
    private ErpBizNoDuplicateService bizNoDuplicateService;

    @Resource
    private AdminUserApi adminUserApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createPurchaseIn(ErpPurchaseInSaveReqVO createReqVO) {
        // 1.1 校验采购订单已审核
        ErpPurchaseOrderDO purchaseOrder = purchaseOrderService.validatePurchaseOrder(createReqVO.getOrderId());
        // 1.2 校验入库项的有效性
        List<ErpPurchaseInItemDO> purchaseInItems = validatePurchaseInItems(createReqVO.getOrderId(), createReqVO.getItems());
        // 1.3 校验结算账户
        accountService.validateAccount(createReqVO.getAccountId());
        // 1.3.1 关账期间不能新增
        periodCloseService.validateBizTimeOpen(createReqVO.getInTime());
        // 1.4 生成入库单号，并校验唯一性
        String no = noRedisDAO.generate(ErpNoRedisDAO.PURCHASE_IN_NO_PREFIX, n -> purchaseInMapper.selectByNo(n) != null);
        if (purchaseInMapper.selectByNo(no) != null) {
            throw exception(PURCHASE_IN_NO_EXISTS);
        }

        // 2.1 插入入库
        ErpPurchaseInDO purchaseIn = BeanUtils.toBean(createReqVO, ErpPurchaseInDO.class, in -> in
                .setNo(no).setStatus(ErpAuditStatus.PROCESS.getStatus()))
                .setOrderNo(purchaseOrder.getNo()).setSupplierId(purchaseOrder.getSupplierId());
        calculateTotalPrice(purchaseIn, purchaseInItems);
        purchaseInMapper.insert(purchaseIn);
        // 2.2 插入入库项
        purchaseInItems.forEach(o -> o.setInId(purchaseIn.getId()));
        purchaseInItemMapper.insertBatch(purchaseInItems);

        // 3. 更新采购订单的入库数量
        updatePurchaseOrderInCount(createReqVO.getOrderId());
        return purchaseIn.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseIn(ErpPurchaseInSaveReqVO updateReqVO) {
        // 1.1 校验存在
        ErpPurchaseInDO purchaseIn = validatePurchaseInExists(updateReqVO.getId());
        if (ErpAuditStatus.APPROVE.getStatus().equals(purchaseIn.getStatus())) {
            throw exception(PURCHASE_IN_UPDATE_FAIL_APPROVE, purchaseIn.getNo());
        }
        periodCloseService.validateBizTimeOpen(purchaseIn.getInTime());
        periodCloseService.validateBizTimeOpen(updateReqVO.getInTime());
        // 1.2 校验采购订单已审核
        ErpPurchaseOrderDO purchaseOrder = purchaseOrderService.validatePurchaseOrder(updateReqVO.getOrderId());
        // 1.3 校验结算账户
        accountService.validateAccount(updateReqVO.getAccountId());
        // 1.4 校验订单项的有效性
        List<ErpPurchaseInItemDO> purchaseInItems = validatePurchaseInItems(updateReqVO.getOrderId(), updateReqVO.getItems());

        // 2.1 更新入库
        ErpPurchaseInDO updateObj = BeanUtils.toBean(updateReqVO, ErpPurchaseInDO.class)
                .setOrderNo(purchaseOrder.getNo()).setSupplierId(purchaseOrder.getSupplierId());
        calculateTotalPrice(updateObj, purchaseInItems);
        purchaseInMapper.updateById(updateObj);
        // 2.2 更新入库项
        updatePurchaseInItemList(updateReqVO.getId(), purchaseInItems);

        // 3.1 更新采购订单的入库数量
        updatePurchaseOrderInCount(updateObj.getOrderId());
        // 3.2 注意：如果采购订单编号变更了，需要更新“老”采购订单的入库数量
        if (ObjectUtil.notEqual(purchaseIn.getOrderId(), updateObj.getOrderId())) {
            updatePurchaseOrderInCount(purchaseIn.getOrderId());
        }
    }

    private void calculateTotalPrice(ErpPurchaseInDO purchaseIn, List<ErpPurchaseInItemDO> purchaseInItems) {
        purchaseIn.setTotalCount(getSumValue(purchaseInItems, ErpPurchaseInItemDO::getCount, BigDecimal::add));
        purchaseIn.setTotalProductPrice(getSumValue(purchaseInItems, ErpPurchaseInItemDO::getTotalPrice, BigDecimal::add, BigDecimal.ZERO));
        purchaseIn.setTotalTaxPrice(getSumValue(purchaseInItems, ErpPurchaseInItemDO::getTaxPrice, BigDecimal::add, BigDecimal.ZERO));
        purchaseIn.setTotalPrice(purchaseIn.getTotalProductPrice().add(purchaseIn.getTotalTaxPrice()));
        // 计算优惠价格
        if (purchaseIn.getDiscountPercent() == null) {
            purchaseIn.setDiscountPercent(BigDecimal.ZERO);
        }
        if (purchaseIn.getOtherPrice() == null) {
            purchaseIn.setOtherPrice(BigDecimal.ZERO);
        }
        purchaseIn.setDiscountPrice(MoneyUtils.priceMultiplyPercent(purchaseIn.getTotalPrice(), purchaseIn.getDiscountPercent()));
        purchaseIn.setTotalPrice(purchaseIn.getTotalPrice().subtract(purchaseIn.getDiscountPrice()).add(purchaseIn.getOtherPrice()));
    }

    private void updatePurchaseOrderInCount(Long orderId) {
        // 1.1 查询已审核入库单，计算入库进度
        List<ErpPurchaseInDO> approvedIns = purchaseInMapper.selectListByOrderIdAndStatus(
                orderId, ErpAuditStatus.APPROVE.getStatus());
        Map<Long, BigDecimal> inCountMap = purchaseInItemMapper.selectOrderItemCountSumMapByInIds(
                convertList(approvedIns, ErpPurchaseInDO::getId));
        // 1.2 查询全部入库单，计算占用数量
        List<ErpPurchaseInDO> allIns = purchaseInMapper.selectListByOrderId(orderId);
        Map<Long, BigDecimal> allCountMap = purchaseInItemMapper.selectOrderItemCountSumMapByInIds(
                convertList(allIns, ErpPurchaseInDO::getId));
        // 1.3 校验全部入库数量未超过采购订单项数量
        List<ErpPurchaseOrderItemDO> orderItems = purchaseOrderService.getPurchaseOrderItemListByOrderId(orderId);
        for (ErpPurchaseOrderItemDO item : orderItems) {
            BigDecimal allCount = allCountMap.getOrDefault(item.getId(), BigDecimal.ZERO);
            BigDecimal maxAllow = ErpOrderQtyUtils.maxAllowIn(item);
            if (allCount.compareTo(maxAllow) > 0) {
                throw exception(PURCHASE_ORDER_ITEM_IN_FAIL_PRODUCT_EXCEED,
                        productService.getProduct(item.getProductId()).getName(), maxAllow);
            }
        }

        // 2. 更新采购订单的入库数量
        purchaseOrderService.updatePurchaseOrderInCount(orderId, inCountMap);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseInStatus(Long id, Integer status) {
        updatePurchaseInStatus(id, status, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseInStatus(Long id, Integer status, String reason) {
        boolean approve = ErpAuditStatus.APPROVE.getStatus().equals(status);
        // 1.1 校验存在
        ErpPurchaseInDO purchaseIn = validatePurchaseInExists(id);
        // 1.2 校验状态
        if (purchaseIn.getStatus().equals(status)) {
            throw exception(approve ? PURCHASE_IN_APPROVE_FAIL : PURCHASE_IN_PROCESS_FAIL);
        }
        // 1.3 校验已付款
        if (!approve && purchaseIn.getPaymentPrice().compareTo(BigDecimal.ZERO) > 0) {
            throw exception(PURCHASE_IN_PROCESS_FAIL_EXISTS_PAYMENT);
        }
        // 1.4 反审必须填写原因
        if (!approve && StrUtil.isBlank(reason)) {
            throw exception(PURCHASE_IN_PROCESS_FAIL_REASON_REQUIRED);
        }
        periodCloseService.validateBizTimeOpen(purchaseIn.getInTime());
        List<ErpPurchaseInItemDO> purchaseInItems = purchaseInItemMapper.selectListByInId(id);
        if (!approve) {
            validateUnapproveNotBreakApprovedReturn(purchaseIn.getOrderId(), id);
            for (ErpPurchaseInItemDO item : purchaseInItems) {
                ErpStockDO stock = stockService.getStock(item.getProductId(), item.getWarehouseId());
                BigDecimal available = stock == null ? BigDecimal.ZERO : stock.getAvailable();
                if (available.compareTo(item.getCount()) < 0) {
                    throw exception(PURCHASE_IN_PROCESS_FAIL_ALREADY_SOLD);
                }
            }
        }

        // 2. 更新状态
        ErpPurchaseInDO updateObj = new ErpPurchaseInDO().setStatus(status);
        if (!approve) {
            updateObj.setAuditReason(reason.trim());
        }
        int updateCount = purchaseInMapper.updateByIdAndStatus(id, purchaseIn.getStatus(), updateObj);
        if (updateCount == 0) {
            throw exception(approve ? PURCHASE_IN_APPROVE_FAIL : PURCHASE_IN_PROCESS_FAIL);
        }

        // 3. 变更库存：有仓的订单行走在途；历史空仓库行只改现存量
        Map<Long, BigDecimal> inboundCostMap = new HashMap<>();
        if (approve) {
            List<BigDecimal> allocated;
            try {
                allocated = ErpPurchaseCostAllocator.allocate(purchaseIn.getOtherPrice(),
                        convertList(purchaseInItems, ErpPurchaseInItemDO::getCount), ErpCostAllocateTypeEnum.DEFAULT);
            } catch (IllegalArgumentException ex) {
                throw exception(PURCHASE_IN_ALLOCATE_FAIL_ZERO_COUNT);
            }
            for (int i = 0; i < purchaseInItems.size(); i++) {
                ErpPurchaseInItemDO item = purchaseInItems.get(i);
                inboundCostMap.put(item.getId(), ErpPurchaseCostAllocator.inboundUnitCost(
                        item.getProductPrice(), item.getCount(), allocated.get(i)));
            }
        }
        Map<Long, ErpPurchaseOrderItemDO> orderItemMap = convertMap(
                purchaseOrderService.getPurchaseOrderItemListByOrderId(purchaseIn.getOrderId()),
                ErpPurchaseOrderItemDO::getId);
        Integer bizType = approve ? ErpStockRecordBizTypeEnum.PURCHASE_IN.getType()
                : ErpStockRecordBizTypeEnum.PURCHASE_IN_CANCEL.getType();
        purchaseInItems.forEach(purchaseInItem -> {
            ErpPurchaseOrderItemDO orderItem = orderItemMap.get(purchaseInItem.getOrderItemId());
            boolean fromInTransit = !ErpBusinessModeEnum.isDropship(purchaseIn.getBusinessMode())
                    && (orderItem == null || orderItem.getWarehouseId() != null);
            BigDecimal count = approve ? purchaseInItem.getCount() : purchaseInItem.getCount().negate();
            List<ErpStockBatchAllocation> allocations;
            if (approve) {
                // 直运主路径：采购入库不强制批次/序列号，空批号不记账、不拦截；不改产品档案开关。
                if (StrUtil.isNotBlank(purchaseInItem.getBatchNo())) {
                    allocations = stockBatchService.increaseOnInbound(purchaseInItem.getProductId(),
                            purchaseInItem.getWarehouseId(), purchaseInItem.getCount(), purchaseInItem.getBatchNo());
                } else {
                    allocations = Collections.emptyList();
                }
                purchaseInItemMapper.updateById(new ErpPurchaseInItemDO().setId(purchaseInItem.getId())
                        .setBatchAllocations(ErpStockBatchAllocation.toJson(allocations)));
                if (StrUtil.isNotBlank(purchaseInItem.getSerialNos())) {
                    serialNumberService.inbound(purchaseInItem.getProductId(), purchaseInItem.getWarehouseId(),
                            purchaseInItem.getBatchNo(), purchaseInItem.getSerialNos(), purchaseInItem.getCount(),
                            bizType, purchaseInItem.getInId(), purchaseInItem.getId());
                }
            } else {
                allocations = ErpStockBatchAllocation.parse(purchaseInItem.getBatchAllocations());
                stockBatchService.rollback(purchaseInItem.getProductId(), purchaseInItem.getWarehouseId(),
                        allocations, true);
            }
            String recordBatchNo = StrUtil.blankToDefault(purchaseInItem.getBatchNo(),
                    ErpStockBatchAllocation.joinBatchNos(allocations));
            ErpStockRecordCreateReqBO recordBO = new ErpStockRecordCreateReqBO(
                    purchaseInItem.getProductId(), purchaseInItem.getWarehouseId(), count,
                    bizType, purchaseInItem.getInId(), purchaseInItem.getId(), purchaseIn.getNo());
            recordBO.setBatchNo(recordBatchNo);
            BigDecimal inboundCost = approve
                    ? inboundCostMap.get(purchaseInItem.getId())
                    : (purchaseInItem.getCostPrice() != null
                    ? purchaseInItem.getCostPrice() : purchaseInItem.getProductPrice());
            if (fromInTransit) {
                ErpStockCostSnapshot snapshot;
                if (approve) {
                    snapshot = stockService.receiveFromInTransit(purchaseInItem.getProductId(),
                            purchaseInItem.getWarehouseId(), purchaseInItem.getCount(), inboundCost);
                    purchaseInItemMapper.updateById(new ErpPurchaseInItemDO().setId(purchaseInItem.getId())
                            .setCostPrice(snapshot.getCostPrice()).setCostAmount(snapshot.getCostAmount()));
                } else {
                    snapshot = stockService.unreceiveToInTransit(purchaseInItem.getProductId(),
                            purchaseInItem.getWarehouseId(), purchaseInItem.getCount(), inboundCost);
                }
                stockRecordService.createStockRecordAfterStockUpdated(recordBO.fillCost(snapshot));
            } else {
                recordBO.setCostPrice(inboundCost);
                ErpStockCostSnapshot snapshot = stockRecordService.createStockRecord(recordBO);
                if (approve) {
                    purchaseInItemMapper.updateById(new ErpPurchaseInItemDO().setId(purchaseInItem.getId())
                            .setCostPrice(snapshot.getCostPrice()).setCostAmount(snapshot.getCostAmount()));
                }
            }
        });
        if (!approve) {
            serialNumberService.unInbound(ErpStockRecordBizTypeEnum.PURCHASE_IN.getType(), id);
        }

        // 4. 更新采购订单的入库数量
        updatePurchaseOrderInCount(purchaseIn.getOrderId());
    }

    @Override
    public void updatePurchaseInPaymentPrice(Long id, BigDecimal paymentPrice) {
        ErpPurchaseInDO purchaseIn = purchaseInMapper.selectById(id);
        if (purchaseIn.getPaymentPrice().equals(paymentPrice)) {
            return;
        }
        if (paymentPrice.compareTo(purchaseIn.getTotalPrice()) > 0) {
            throw exception(PURCHASE_IN_FAIL_PAYMENT_PRICE_EXCEED, amount(paymentPrice), amount(purchaseIn.getTotalPrice()));
        }
        purchaseInMapper.updateById(new ErpPurchaseInDO().setId(id).setPaymentPrice(paymentPrice));
    }

    private List<ErpPurchaseInItemDO> validatePurchaseInItems(Long orderId, List<ErpPurchaseInSaveReqVO.Item> list) {
        Map<Long, ErpPurchaseOrderItemDO> orderItemMap = convertMap(
                purchaseOrderService.getPurchaseOrderItemListByOrderId(orderId), ErpPurchaseOrderItemDO::getId);
        list.forEach(item -> {
            ErpPurchaseOrderItemDO orderItem = orderItemMap.get(item.getOrderItemId());
            if (orderItem != null && orderItem.getWarehouseId() != null
                    && ObjectUtil.notEqual(orderItem.getWarehouseId(), item.getWarehouseId())) {
                throw exception(PURCHASE_IN_ITEM_WAREHOUSE_NOT_MATCH);
            }
        });
        List<ErpProductDO> productList = productService.validProductList(
                convertSet(list, ErpPurchaseInSaveReqVO.Item::getProductId));
        Map<Long, ErpProductDO> productMap = convertMap(productList, ErpProductDO::getId);
        // 2. 转化为 ErpPurchaseInItemDO 列表
        return convertList(list, o -> BeanUtils.toBean(o, ErpPurchaseInItemDO.class, item -> {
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

    private void updatePurchaseInItemList(Long id, List<ErpPurchaseInItemDO> newList) {
        // 第一步，对比新老数据，获得添加、修改、删除的列表
        List<ErpPurchaseInItemDO> oldList = purchaseInItemMapper.selectListByInId(id);
        List<List<ErpPurchaseInItemDO>> diffList = diffList(oldList, newList, // id 不同，就认为是不同的记录
                (oldVal, newVal) -> oldVal.getId().equals(newVal.getId()));

        // 第二步，批量添加、修改、删除
        if (CollUtil.isNotEmpty(diffList.get(0))) {
            diffList.get(0).forEach(o -> o.setInId(id));
            purchaseInItemMapper.insertBatch(diffList.get(0));
        }
        if (CollUtil.isNotEmpty(diffList.get(1))) {
            purchaseInItemMapper.updateBatch(diffList.get(1));
        }
        if (CollUtil.isNotEmpty(diffList.get(2))) {
            purchaseInItemMapper.deleteByIds(convertList(diffList.get(2), ErpPurchaseInItemDO::getId));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePurchaseIn(List<Long> ids) {
        // 1. 校验不处于已审批
        List<ErpPurchaseInDO> purchaseIns = purchaseInMapper.selectByIds(ids);
        if (CollUtil.isEmpty(purchaseIns)) {
            return;
        }
        purchaseIns.forEach(purchaseIn -> {
            if (ErpAuditStatus.APPROVE.getStatus().equals(purchaseIn.getStatus())) {
                throw exception(PURCHASE_IN_DELETE_FAIL_APPROVE, purchaseIn.getNo());
            }
            periodCloseService.validateBizTimeOpen(purchaseIn.getInTime());
        });

        // 2. 遍历删除，并记录操作日志
        purchaseIns.forEach(purchaseIn -> {
            // 2.1 删除订单
            bizNoDuplicateService.releaseDeletedNo(ErpBizNoDuplicateService.PURCHASE_IN,
                    purchaseIn.getNo(), purchaseIn.getId());
            purchaseInMapper.deleteById(purchaseIn.getId());
            // 2.2 删除订单项
            purchaseInItemMapper.deleteByInId(purchaseIn.getId());

            // 2.3 更新采购订单的入库数量
            updatePurchaseOrderInCount(purchaseIn.getOrderId());
        });

    }

    /**
     * 反审后剩余已审核入库不得小于已审核退货。
     */
    private void validateUnapproveNotBreakApprovedReturn(Long orderId, Long currentInId) {
        List<ErpPurchaseReturnDO> approvedReturns = purchaseReturnMapper.selectListByOrderIdAndStatus(
                orderId, ErpAuditStatus.APPROVE.getStatus());
        if (CollUtil.isEmpty(approvedReturns)) {
            return;
        }
        Map<Long, BigDecimal> returnQty = purchaseReturnItemMapper.selectOrderItemCountSumMapByReturnIds(
                convertList(approvedReturns, ErpPurchaseReturnDO::getId));
        List<ErpPurchaseInDO> approvedIns = purchaseInMapper.selectListByOrderIdAndStatus(
                orderId, ErpAuditStatus.APPROVE.getStatus());
        List<Long> remainingInIds = new ArrayList<>();
        for (ErpPurchaseInDO in : approvedIns) {
            if (!currentInId.equals(in.getId())) {
                remainingInIds.add(in.getId());
            }
        }
        Map<Long, BigDecimal> inQty = purchaseInItemMapper.selectOrderItemCountSumMapByInIds(remainingInIds);
        Map<Long, Long> productIdMap = convertMap(
                purchaseOrderService.getPurchaseOrderItemListByOrderId(orderId),
                ErpPurchaseOrderItemDO::getId, ErpPurchaseOrderItemDO::getProductId);
        ErpOrderQtyUtils.assertNotExceed(returnQty, inQty, orderItemId -> {
            Long productId = productIdMap.get(orderItemId);
            ErpProductDO product = productId == null ? null : productService.getProduct(productId);
            return product != null && StrUtil.isNotBlank(product.getName())
                    ? product.getName() : String.valueOf(orderItemId);
        }, PURCHASE_IN_PROCESS_FAIL_EXISTS_RETURN);
    }

    private ErpPurchaseInDO validatePurchaseInExists(Long id) {
        ErpPurchaseInDO purchaseIn = purchaseInMapper.selectById(id);
        if (purchaseIn == null) {
            throw exception(PURCHASE_IN_NOT_EXISTS);
        }
        return purchaseIn;
    }

    @Override
    public ErpPurchaseInDO getPurchaseIn(Long id) {
        return purchaseInMapper.selectById(id);
    }

    @Override
    public ErpPurchaseInDO validatePurchaseIn(Long id) {
        ErpPurchaseInDO purchaseIn = validatePurchaseInExists(id);
        if (ObjectUtil.notEqual(purchaseIn.getStatus(), ErpAuditStatus.APPROVE.getStatus())) {
            throw exception(PURCHASE_IN_NOT_APPROVE);
        }
        return purchaseIn;
    }

    @Override
    public PageResult<ErpPurchaseInDO> getPurchaseInPage(ErpPurchaseInPageReqVO pageReqVO) {
        return purchaseInMapper.selectPage(pageReqVO);
    }

    // ==================== 采购入库项 ====================

    @Override
    public List<ErpPurchaseInItemDO> getPurchaseInItemListByInId(Long inId) {
        return purchaseInItemMapper.selectListByInId(inId);
    }

    @Override
    public List<ErpPurchaseInItemDO> getPurchaseInItemListByInIds(Collection<Long> inIds) {
        if (CollUtil.isEmpty(inIds)) {
            return Collections.emptyList();
        }
        return purchaseInItemMapper.selectListByInIds(inIds);
    }

    @Override
    public Long getPurchaseInItemCountByProductId(Long productId) {
        return purchaseInItemMapper.selectCount(ErpPurchaseInItemDO::getProductId, productId);
    }

}
