package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.stock.ErpStockPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockMapper;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.function.ToIntFunction;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.util.ErpNumberUtils.qty;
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
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (count.compareTo(BigDecimal.ZERO) < 0) {
            BigDecimal available = available(stock);
            if (!NEGATIVE_STOCK_COUNT_ENABLE && available.add(count).compareTo(BigDecimal.ZERO) < 0) {
                throw exception(STOCK_COUNT_NEGATIVE, productService.getProduct(productId).getName(),
                        warehouseService.getWarehouse(warehouseId).getName(), qty(available), qty(count));
            }
        }

        int updateCount = stockMapper.updateCountIncrement(stock.getId(), count, NEGATIVE_STOCK_COUNT_ENABLE);
        if (updateCount == 0) {
            throw exception(STOCK_COUNT_NEGATIVE2, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
        return nvl(stock.getCount()).add(count);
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
    public void shipFromReserved(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            return;
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (nvl(stock.getReservedCount()).compareTo(count) < 0) {
            throw exception(STOCK_RESERVED_NOT_ENOUGH, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
        updateOrThrow(productId, warehouseId,
                id -> stockMapper.updateShipFromReserved(id, count, NEGATIVE_STOCK_COUNT_ENABLE),
                STOCK_RESERVED_NOT_ENOUGH);
    }

    @Override
    public void unshipToReserved(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            return;
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        int updateCount = stockMapper.updateUnshipToReserved(stock.getId(), count);
        if (updateCount == 0) {
            throw exception(STOCK_COUNT_NEGATIVE2, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
    }

    @Override
    public void receiveFromInTransit(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            return;
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (nvl(stock.getInTransitCount()).compareTo(count) < 0) {
            throw exception(STOCK_IN_TRANSIT_NOT_ENOUGH, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName());
        }
        updateOrThrow(productId, warehouseId, id -> stockMapper.updateReceiveFromInTransit(id, count),
                STOCK_IN_TRANSIT_NOT_ENOUGH);
    }

    @Override
    public void unreceiveToInTransit(Long productId, Long warehouseId, BigDecimal count) {
        if (!positive(count)) {
            return;
        }
        ErpStockDO stock = getOrCreateStock(productId, warehouseId);
        if (!NEGATIVE_STOCK_COUNT_ENABLE && available(stock).compareTo(count) < 0) {
            throw exception(STOCK_COUNT_NEGATIVE, productService.getProduct(productId).getName(),
                    warehouseService.getWarehouse(warehouseId).getName(), qty(available(stock)), qty(count.negate()));
        }
        updateOrThrow(productId, warehouseId,
                id -> stockMapper.updateUnreceiveToInTransit(id, count, NEGATIVE_STOCK_COUNT_ENABLE),
                STOCK_COUNT_NEGATIVE2);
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
                .setInTransitCount(BigDecimal.ZERO);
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

}
