package cn.iocoder.yudao.module.erp.service.stock;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.batch.ErpStockBatchPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockBatchDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockBatchMapper;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockBatchAllocation;
import cn.iocoder.yudao.module.erp.service.stock.util.ErpOrderQtyUtils;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_BATCH_NOT_ENOUGH;

/**
 * ERP 库存批次 Service 实现
 */
@Service
@Validated
public class ErpStockBatchServiceImpl implements ErpStockBatchService {

    @Resource
    private ErpStockBatchMapper stockBatchMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<ErpStockBatchAllocation> increaseOnInbound(Long productId, Long warehouseId,
                                                           BigDecimal count, String batchNo) {
        if (StrUtil.isBlank(batchNo) || count == null || count.compareTo(BigDecimal.ZERO) <= 0) {
            return Collections.emptyList();
        }
        increase(productId, warehouseId, batchNo.trim(), count);
        return List.of(new ErpStockBatchAllocation(batchNo.trim(), count));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<ErpStockBatchAllocation> decreaseOnOutbound(Long productId, Long warehouseId,
                                                            BigDecimal count, String batchNo) {
        if (count == null || count.compareTo(BigDecimal.ZERO) <= 0) {
            return Collections.emptyList();
        }
        if (StrUtil.isNotBlank(batchNo)) {
            decreaseSpecified(productId, warehouseId, batchNo.trim(), count);
            return List.of(new ErpStockBatchAllocation(batchNo.trim(), count));
        }
        List<ErpStockBatchDO> batches = stockBatchMapper.selectListInStockFifo(productId, warehouseId);
        if (CollUtil.isEmpty(batches)) {
            return Collections.emptyList();
        }
        BigDecimal remain = count;
        List<ErpStockBatchAllocation> allocations = new ArrayList<>();
        for (ErpStockBatchDO batch : batches) {
            if (remain.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            BigDecimal take = remain.min(ErpOrderQtyUtils.nvl(batch.getCount()));
            if (take.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            decreaseById(batch.getId(), productId, warehouseId, take);
            allocations.add(new ErpStockBatchAllocation(batch.getBatchNo(), take));
            remain = remain.subtract(take);
        }
        if (remain.compareTo(BigDecimal.ZERO) > 0) {
            throw exception(STOCK_BATCH_NOT_ENOUGH, productId, warehouseId);
        }
        return allocations;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollback(Long productId, Long warehouseId, List<ErpStockBatchAllocation> allocations, boolean inbound) {
        if (CollUtil.isEmpty(allocations)) {
            return;
        }
        for (ErpStockBatchAllocation allocation : allocations) {
            if (allocation == null || StrUtil.isBlank(allocation.getBatchNo())
                    || allocation.getCount() == null || allocation.getCount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (inbound) {
                decreaseSpecified(productId, warehouseId, allocation.getBatchNo(), allocation.getCount());
            } else {
                increase(productId, warehouseId, allocation.getBatchNo(), allocation.getCount());
            }
        }
    }

    @Override
    public List<ErpStockBatchDO> getInStockList(Long productId, Long warehouseId) {
        return stockBatchMapper.selectListInStockFifo(productId, warehouseId);
    }

    @Override
    public PageResult<ErpStockBatchDO> getStockBatchPage(ErpStockBatchPageReqVO pageReqVO) {
        return stockBatchMapper.selectPage(pageReqVO);
    }

    private void increase(Long productId, Long warehouseId, String batchNo, BigDecimal count) {
        ErpStockBatchDO existing = stockBatchMapper.selectByProductWarehouseBatch(productId, warehouseId, batchNo);
        if (existing == null) {
            stockBatchMapper.insert(ErpStockBatchDO.builder()
                    .productId(productId).warehouseId(warehouseId).batchNo(batchNo).count(count)
                    .build());
            return;
        }
        stockBatchMapper.increaseCount(existing.getId(), count);
    }

    private void decreaseSpecified(Long productId, Long warehouseId, String batchNo, BigDecimal count) {
        ErpStockBatchDO existing = stockBatchMapper.selectByProductWarehouseBatch(productId, warehouseId, batchNo);
        if (existing == null) {
            throw exception(STOCK_BATCH_NOT_ENOUGH, productId, warehouseId);
        }
        decreaseById(existing.getId(), productId, warehouseId, count);
    }

    private void decreaseById(Long id, Long productId, Long warehouseId, BigDecimal count) {
        int updateCount = stockBatchMapper.decreaseCount(id, count);
        if (updateCount == 0) {
            throw exception(STOCK_BATCH_NOT_ENOUGH, productId, warehouseId);
        }
    }

}
