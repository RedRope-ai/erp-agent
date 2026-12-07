package cn.iocoder.yudao.module.erp.dal.mysql.stock;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockBatchDO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.math.BigDecimal;
import java.util.List;

/**
 * ERP 库存批次 Mapper
 */
@Mapper
public interface ErpStockBatchMapper extends BaseMapperX<ErpStockBatchDO> {

    default ErpStockBatchDO selectByProductWarehouseBatch(Long productId, Long warehouseId, String batchNo) {
        return selectOne(new LambdaQueryWrapperX<ErpStockBatchDO>()
                .eq(ErpStockBatchDO::getProductId, productId)
                .eq(ErpStockBatchDO::getWarehouseId, warehouseId)
                .eq(ErpStockBatchDO::getBatchNo, batchNo));
    }

    default List<ErpStockBatchDO> selectListInStockFifo(Long productId, Long warehouseId) {
        return selectList(new LambdaQueryWrapperX<ErpStockBatchDO>()
                .eq(ErpStockBatchDO::getProductId, productId)
                .eq(ErpStockBatchDO::getWarehouseId, warehouseId)
                .gt(ErpStockBatchDO::getCount, BigDecimal.ZERO)
                .orderByAsc(ErpStockBatchDO::getCreateTime)
                .orderByAsc(ErpStockBatchDO::getId));
    }

    default int increaseCount(Long id, BigDecimal count) {
        return update(null, new LambdaUpdateWrapper<ErpStockBatchDO>()
                .eq(ErpStockBatchDO::getId, id)
                .setSql("count = count + " + count.toPlainString()));
    }

    default int decreaseCount(Long id, BigDecimal count) {
        return update(null, new LambdaUpdateWrapper<ErpStockBatchDO>()
                .eq(ErpStockBatchDO::getId, id)
                .ge(ErpStockBatchDO::getCount, count)
                .setSql("count = count - " + count.toPlainString()));
    }

}
