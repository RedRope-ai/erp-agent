package cn.iocoder.yudao.module.erp.dal.mysql.stock;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.stock.ErpStockPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * ERP 产品库存 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ErpStockMapper extends BaseMapperX<ErpStockDO> {

    default PageResult<ErpStockDO> selectPage(ErpStockPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ErpStockDO>()
                .eqIfPresent(ErpStockDO::getProductId, reqVO.getProductId())
                .eqIfPresent(ErpStockDO::getWarehouseId, reqVO.getWarehouseId())
                .orderByDesc(ErpStockDO::getId));
    }

    default ErpStockDO selectByProductIdAndWarehouseId(Long productId, Long warehouseId) {
        return selectOne(ErpStockDO::getProductId, productId,
                ErpStockDO::getWarehouseId, warehouseId);
    }

    default int updateCountIncrement(Long id, BigDecimal count, boolean negativeEnable) {
        return updateCountIncrement(id, count, negativeEnable, null);
    }

    default int updateCountIncrement(Long id, BigDecimal count, boolean negativeEnable, BigDecimal unitCost) {
        return updateCountIncrement(id, count, negativeEnable, unitCost, null, null);
    }

    default int updateCountIncrement(Long id, BigDecimal count, boolean negativeEnable, BigDecimal unitCost,
                                     BigDecimal expectedCount, BigDecimal expectedUnitCost) {
        LambdaUpdateWrapper<ErpStockDO> updateWrapper = new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id);
        if (expectedCount != null) {
            updateWrapper.eq(ErpStockDO::getCount, expectedCount);
        }
        if (expectedUnitCost != null) {
            updateWrapper.apply("IFNULL(unit_cost, 0) = {0}", expectedUnitCost);
        }
        if (count.compareTo(BigDecimal.ZERO) > 0) {
            updateWrapper.setSql("count = count + " + count.toPlainString());
        } else if (count.compareTo(BigDecimal.ZERO) < 0) {
            if (!negativeEnable) {
                // 出库类只看可用量，避免击穿预占
                updateWrapper.apply("count - IFNULL(reserved_count, 0) >= {0}", count.abs());
            }
            updateWrapper.setSql("count = count - " + count.abs().toPlainString());
        }
        if (unitCost != null) {
            updateWrapper.set(ErpStockDO::getUnitCost, unitCost);
        }
        return update(null, updateWrapper);
    }

    default int increaseReservedCount(Long id, BigDecimal count) {
        return update(null, new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id)
                .apply("count - IFNULL(reserved_count, 0) >= {0}", count)
                .setSql("reserved_count = reserved_count + " + count.toPlainString()));
    }

    default int decreaseReservedCount(Long id, BigDecimal count) {
        return update(null, new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id)
                .ge(ErpStockDO::getReservedCount, count)
                .setSql("reserved_count = reserved_count - " + count.toPlainString()));
    }

    default int increaseInTransitCount(Long id, BigDecimal count) {
        return update(null, new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id)
                .setSql("in_transit_count = in_transit_count + " + count.toPlainString()));
    }

    default int decreaseInTransitCount(Long id, BigDecimal count) {
        return update(null, new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id)
                .ge(ErpStockDO::getInTransitCount, count)
                .setSql("in_transit_count = in_transit_count - " + count.toPlainString()));
    }

    default int updateShipFromReserved(Long id, BigDecimal count, boolean negativeEnable) {
        return updateShipFromReserved(id, count, negativeEnable, null);
    }

    default int updateShipFromReserved(Long id, BigDecimal count, boolean negativeEnable, BigDecimal unitCost) {
        LambdaUpdateWrapper<ErpStockDO> updateWrapper = new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id)
                .ge(ErpStockDO::getReservedCount, count);
        if (!negativeEnable) {
            updateWrapper.ge(ErpStockDO::getCount, count);
        }
        updateWrapper.setSql("reserved_count = reserved_count - " + count.toPlainString()
                + ", count = count - " + count.toPlainString());
        if (unitCost != null) {
            updateWrapper.set(ErpStockDO::getUnitCost, unitCost);
        }
        return update(null, updateWrapper);
    }

    default int updateUnshipToReserved(Long id, BigDecimal count) {
        return updateUnshipToReserved(id, count, null);
    }

    default int updateUnshipToReserved(Long id, BigDecimal count, BigDecimal unitCost) {
        LambdaUpdateWrapper<ErpStockDO> updateWrapper = new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id)
                .setSql("reserved_count = reserved_count + " + count.toPlainString()
                        + ", count = count + " + count.toPlainString());
        if (unitCost != null) {
            updateWrapper.set(ErpStockDO::getUnitCost, unitCost);
        }
        return update(null, updateWrapper);
    }

    default int updateReceiveFromInTransit(Long id, BigDecimal count) {
        return updateReceiveFromInTransit(id, count, null);
    }

    default int updateReceiveFromInTransit(Long id, BigDecimal count, BigDecimal unitCost) {
        LambdaUpdateWrapper<ErpStockDO> updateWrapper = new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id)
                .ge(ErpStockDO::getInTransitCount, count)
                .setSql("in_transit_count = in_transit_count - " + count.toPlainString()
                        + ", count = count + " + count.toPlainString());
        if (unitCost != null) {
            updateWrapper.set(ErpStockDO::getUnitCost, unitCost);
        }
        return update(null, updateWrapper);
    }

    default int updateUnreceiveToInTransit(Long id, BigDecimal count, boolean negativeEnable) {
        return updateUnreceiveToInTransit(id, count, negativeEnable, null);
    }

    default int updateUnreceiveToInTransit(Long id, BigDecimal count, boolean negativeEnable, BigDecimal unitCost) {
        LambdaUpdateWrapper<ErpStockDO> updateWrapper = new LambdaUpdateWrapper<ErpStockDO>()
                .eq(ErpStockDO::getId, id)
                .ge(ErpStockDO::getCount, count);
        if (!negativeEnable) {
            updateWrapper.apply("count - IFNULL(reserved_count, 0) >= {0}", count);
        }
        updateWrapper.setSql("in_transit_count = in_transit_count + " + count.toPlainString()
                + ", count = count - " + count.toPlainString());
        if (unitCost != null) {
            updateWrapper.set(ErpStockDO::getUnitCost, unitCost);
        }
        return update(null, updateWrapper);
    }

    default BigDecimal selectSumByProductId(Long productId) {
        // SQL sum 查询
        List<Map<String, Object>> result = selectMaps(new QueryWrapper<ErpStockDO>()
                .select("SUM(count) AS sum_count")
                .eq("product_id", productId));
        // 获得数量
        if (CollUtil.isEmpty(result)) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(MapUtil.getDouble(result.get(0), "sum_count", 0D));
    }

}
