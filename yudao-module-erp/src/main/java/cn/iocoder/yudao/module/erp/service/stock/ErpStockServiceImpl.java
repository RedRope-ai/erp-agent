package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.stock.ErpStockPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockMapper;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockCostSnapshot;
import cn.iocoder.yudao.module.erp.service.stock.util.ErpStockCostCalculator;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.function.ToIntFunction;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.util.ErpNumberUtils.qty;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_COUNT_CONCURRENT;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_COUNT_NEGATIVE;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_COUNT_NEGATIVE2;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_IN_TRANSIT_NOT_ENOUGH;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_RESERVED_NOT_ENOUGH;

/**
 * ERP 产品库存 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
@Slf4j
public class ErpStockServiceImpl implements ErpStockService {

    /**
     * 允许库存为负数
     *
     * TODO 芋艿：后续做成 db 配置
     */
    private static final Boolean NEGATIVE_STOCK_COUNT_ENABLE = false;

    @Resource
    private ErpProductService productService;
    @Resource
    private ErpWarehouseService warehouseService;

    @Resource
    private ErpStockMapper stockMapper;

    @Override
    public ErpStockDO getStock(Long id) {
        return stockMapper.selectById(id);
    }

    @Override
    public ErpStockDO getStock(Long productId, Long warehouseId) {
        return stockMapper.selectByProductIdAndWarehouseId(productId, warehouseId);
    }

    @Override
    public BigDecimal getStockCount(Long productId) {
        BigDecimal count = stockMapper.selectSumByProductId(productId);
        return count != null ? count : BigDecimal.ZERO;
    }

    @Override
    public PageResult<ErpStockDO> getStockPage(ErpStockPageReqVO pageReqVO) {
        return stockMapper.selectPage(pageReqVO);
    }

    @Override
    public BigDecimal updateStockCountIncrement(Long productId, Long warehouseId, BigDecimal count) {
        return applyCountChange(productId, warehouseId, count, null).getCountAfter();
    }

    @Override
    public ErpStockCostSnapshot applyCountChange(Long productId, Long warehouseId, BigDecimal count,
                                                 BigDecimal costPrice) {
        for (int attempt = 0; attempt < 3; attempt++) {
            ErpStockCostSnapshot snapshot = tryApplyCountChange(productId, warehouseId, count, costPrice);
            if (snapshot != null) {
                return snapshot;
            }
        }
        throw exception(STOCK_COUNT_CONCURRENT);
    }

    private ErpStockCostSnapshot tryApplyCountChange(Long productId, Long warehouseId, BigDecimal count,
                                                     BigDecimal costPrice) {
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (count.compareTo(BigDecimal.ZERO) < 0) {
            BigDecimal availableQty = available(stock);
            if (!NEGATIVE_STOCK_COUNT_ENABLE && availableQty.add(count).compareTo(BigDecimal.ZERO) < 0) {
                throw exception(STOCK_COUNT_NEGATIVE, productService.getProduct(productId).getName(),
                        warehouseService.getWarehouse(warehouseId).getName(), qty(availableQty), qty(count));
            }
        }
        BigDecimal qty = count.abs();
        BigDecimal oldCount = nvl(stock.getCount());
        BigDecimal oldCost = nvl(stock.getUnitCost());
        BigDecimal snapshotPrice;
        BigDecimal newUnitCost;
        if (count.compareTo(BigDecimal.ZERO) > 0) {
            if (costPrice != null) {
                snapshotPrice = costPrice;
                newUnitCost = ErpStockCostCalculator.weightedAverage(oldCount, oldCost, qty, costPrice);
            } else {
                log.info("库存成本跳过加权入库：productId={}, warehouseId={}, count={}", productId, warehouseId, count);
                snapshotPrice = oldCost;
                newUnitCost = null;
            }
        } else if (count.compareTo(BigDecimal.ZERO) < 0) {
            if (costPrice != null) {
                snapshotPrice = costPrice;
                newUnitCost = ErpStockCostCalculator.reverseWeightedAverage(oldCount, oldCost, qty, costPrice);
            } else {
                snapshotPrice = oldCost;
                newUnitCost = ErpStockCostCalculator.unitCostAfterOutbound(oldCount, oldCost, qty);
            }
        } else {
            return new ErpStockCostSnapshot(oldCost, BigDecimal.ZERO, oldCount, oldCost);
        }
        int updateCount = stockMapper.updateCountIncrement(stock.getId(), count, NEGATIVE_STOCK_COUNT_ENABLE,
                newUnitCost, oldCount, oldCost);
        if (updateCount == 0) {
            return null;
        }
        BigDecimal countAfter = oldCount.add(count);
        BigDecimal unitAfter = newUnitCost != null ? newUnitCost : oldCost;
        return new ErpStockCostSnapshot(snapshotPrice, ErpStockCostCalculator.costAmount(qty, snapshotPrice),
                countAfter, unitAfter);
    }

    @Override
    public void reserve(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            return;
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        BigDecimal available = available(stock);
        if (available.compareTo(count) < 0) {
            throw exception(STOCK_COUNT_NEGATIVE, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName(), qty(available), qty(count));
        }
        updateOrThrow(productId, warehouseId, id -> stockMapper.increaseReservedCount(id, count),
                STOCK_COUNT_NEGATIVE2);
    }

    @Override
    public void unreserve(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            return;
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (nvl(stock.getReservedCount()).compareTo(count) < 0) {
            throw exception(STOCK_RESERVED_NOT_ENOUGH, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
        updateOrThrow(productId, warehouseId, id -> stockMapper.decreaseReservedCount(id, count),
                STOCK_RESERVED_NOT_ENOUGH);
    }

    @Override
    public void addInTransit(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            return;
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        int updateCount = stockMapper.increaseInTransitCount(stock.getId(), count);
        if (updateCount == 0) {
            throw exception(STOCK_COUNT_NEGATIVE2, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
    }

    @Override
    public void removeInTransit(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            return;
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (nvl(stock.getInTransitCount()).compareTo(count) < 0) {
            throw exception(STOCK_IN_TRANSIT_NOT_ENOUGH, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
        updateOrThrow(productId, warehouseId, id -> stockMapper.decreaseInTransitCount(id, count),
                STOCK_IN_TRANSIT_NOT_ENOUGH);
    }

    @Override
    public ErpStockCostSnapshot shipFromReserved(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            ErpStockDO stock = getOrCreateStock(productId, warehouseId);
            return snapshot(nvl(stock.getUnitCost()), BigDecimal.ZERO, nvl(stock.getCount()), nvl(stock.getUnitCost()));
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (nvl(stock.getReservedCount()).compareTo(count) < 0) {
            throw exception(STOCK_RESERVED_NOT_ENOUGH, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
        BigDecimal costPrice = nvl(stock.getUnitCost());
        BigDecimal newUnitCost = ErpStockCostCalculator.unitCostAfterOutbound(stock.getCount(), stock.getUnitCost(), count);
        updateOrThrow(productId, warehouseId,
                id -> stockMapper.updateShipFromReserved(id, count, NEGATIVE_STOCK_COUNT_ENABLE, newUnitCost),
                STOCK_RESERVED_NOT_ENOUGH);
        return snapshot(costPrice, ErpStockCostCalculator.costAmount(count, costPrice),
                nvl(stock.getCount()).subtract(count), newUnitCost);
    }

    @Override
    public ErpStockCostSnapshot unshipToReserved(Long productId, Long warehouseId, BigDecimal count,
                                                 BigDecimal originalOutboundCost) {
        if (!positive(count)) {
            ErpStockDO stock = getOrCreateStock(productId, warehouseId);
            return snapshot(nvl(stock.getUnitCost()), BigDecimal.ZERO, nvl(stock.getCount()), nvl(stock.getUnitCost()));
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        BigDecimal oldCount = nvl(stock.getCount());
        BigDecimal snapshotPrice = originalOutboundCost != null ? originalOutboundCost : nvl(stock.getUnitCost());
        BigDecimal newUnitCost = oldCount.compareTo(BigDecimal.ZERO) == 0
                ? ErpStockCostCalculator.nvl(originalOutboundCost)
                : nvl(stock.getUnitCost());
        int updateCount = stockMapper.updateUnshipToReserved(stock.getId(), count, newUnitCost);
        if (updateCount == 0) {
            throw exception(STOCK_COUNT_NEGATIVE2, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
        return snapshot(snapshotPrice, ErpStockCostCalculator.costAmount(count, snapshotPrice),
                oldCount.add(count), newUnitCost);
    }

    @Override
    public ErpStockCostSnapshot receiveFromInTransit(Long productId, Long warehouseId, BigDecimal count,
                                                     BigDecimal inboundUnitCost) {
        if (!positive(count)) {
            ErpStockDO stock = getOrCreateStock(productId, warehouseId);
            return snapshot(nvl(stock.getUnitCost()), BigDecimal.ZERO, nvl(stock.getCount()), nvl(stock.getUnitCost()));
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (nvl(stock.getInTransitCount()).compareTo(count) < 0) {
            throw exception(STOCK_IN_TRANSIT_NOT_ENOUGH, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
        BigDecimal snapshotPrice;
        BigDecimal newUnitCost;
        if (inboundUnitCost != null) {
            snapshotPrice = inboundUnitCost;
            newUnitCost = ErpStockCostCalculator.weightedAverage(stock.getCount(), stock.getUnitCost(),
                    count, inboundUnitCost);
        } else {
            log.info("库存成本跳过加权入库：productId={}, warehouseId={}, count={}", productId, warehouseId, count);
            snapshotPrice = nvl(stock.getUnitCost());
            newUnitCost = null;
        }
        updateOrThrow(productId, warehouseId,
                id -> stockMapper.updateReceiveFromInTransit(id, count, newUnitCost),
                STOCK_IN_TRANSIT_NOT_ENOUGH);
        return snapshot(snapshotPrice, ErpStockCostCalculator.costAmount(count, snapshotPrice),
                nvl(stock.getCount()).add(count), newUnitCost != null ? newUnitCost : nvl(stock.getUnitCost()));
    }

    @Override
    public ErpStockCostSnapshot unreceiveToInTransit(Long productId, Long warehouseId, BigDecimal count,
                                                     BigDecimal originalInboundCost) {
        if (!positive(count)) {
            ErpStockDO stock = getOrCreateStock(productId, warehouseId);
            return snapshot(nvl(stock.getUnitCost()), BigDecimal.ZERO, nvl(stock.getCount()), nvl(stock.getUnitCost()));
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (!NEGATIVE_STOCK_COUNT_ENABLE && available(stock).compareTo(count) < 0) {
            throw exception(STOCK_COUNT_NEGATIVE, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName(), qty(available(stock)), qty(count.negate()));
        }
        BigDecimal snapshotPrice;
        BigDecimal newUnitCost;
        if (originalInboundCost != null) {
            snapshotPrice = originalInboundCost;
            newUnitCost = ErpStockCostCalculator.reverseWeightedAverage(stock.getCount(), stock.getUnitCost(),
                    count, originalInboundCost);
        } else {
            snapshotPrice = nvl(stock.getUnitCost());
            newUnitCost = ErpStockCostCalculator.unitCostAfterOutbound(stock.getCount(), stock.getUnitCost(), count);
        }
        updateOrThrow(productId, warehouseId,
                id -> stockMapper.updateUnreceiveToInTransit(id, count, NEGATIVE_STOCK_COUNT_ENABLE, newUnitCost),
                STOCK_COUNT_NEGATIVE2);
        return snapshot(snapshotPrice, ErpStockCostCalculator.costAmount(count, snapshotPrice),
                nvl(stock.getCount()).subtract(count), newUnitCost);
    }

    private void updateOrThrow(Long productId, Long warehouseId, ToIntFunction<Long> updater,
                               ErrorCode missCode) {
        ErpStockDO stock = stockMapper.selectByProductIdAndWarehouseId(productId, warehouseId);
        int updateCount = updater.applyAsInt(stock.getId());
        if (updateCount == 0) {
            throw exception(missCode, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
    }

    private ErpStockDO getOrCreateStock(Long productId, Long warehouseId) {
        ErpStockDO stock = stockMapper.selectByProductIdAndWarehouseId(productId, warehouseId);
        if (stock != null) {
            return stock;
        }
        stock = new ErpStockDO()
                .setProductId(productId)
                .setWarehouseId(warehouseId)
                .setCount(BigDecimal.ZERO)
                .setReservedCount(BigDecimal.ZERO)
                .setInTransitCount(BigDecimal.ZERO)
                .setUnitCost(BigDecimal.ZERO);
        try {
            stockMapper.insert(stock);
            return stock;
        } catch (DuplicateKeyException ex) {
            ErpStockDO exists = stockMapper.selectByProductIdAndWarehouseId(productId, warehouseId);
            if (exists != null) {
                return exists;
            }
            throw ex;
        }
    }

    private static boolean positive(BigDecimal count) {
        return count != null && count.compareTo(BigDecimal.ZERO) > 0;
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static BigDecimal available(ErpStockDO stock) {
        return stock.getAvailable();
    }

    private static ErpStockCostSnapshot snapshot(BigDecimal costPrice, BigDecimal costAmount,
                                                 BigDecimal countAfter, BigDecimal unitCostAfter) {
        return new ErpStockCostSnapshot(costPrice, costAmount, countAfter, unitCostAfter);
    }

}
