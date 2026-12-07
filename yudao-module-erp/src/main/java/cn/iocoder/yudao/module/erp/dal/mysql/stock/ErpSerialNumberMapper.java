package cn.iocoder.yudao.module.erp.dal.mysql.stock;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpSerialNumberDO;
import cn.iocoder.yudao.module.erp.enums.stock.ErpSerialStatusEnum;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * ERP 序列号 Mapper
 */
@Mapper
public interface ErpSerialNumberMapper extends BaseMapperX<ErpSerialNumberDO> {

    default ErpSerialNumberDO selectByProductIdAndSerialNo(Long productId, String serialNo) {
        return selectOne(ErpSerialNumberDO::getProductId, productId,
                ErpSerialNumberDO::getSerialNo, serialNo);
    }

    default List<ErpSerialNumberDO> selectListByBiz(Integer bizType, Long bizId) {
        return selectList(new LambdaQueryWrapperX<ErpSerialNumberDO>()
                .eq(ErpSerialNumberDO::getBizType, bizType)
                .eq(ErpSerialNumberDO::getBizId, bizId));
    }

    default List<ErpSerialNumberDO> selectListInStock(Long productId, Long warehouseId) {
        return selectList(new LambdaQueryWrapperX<ErpSerialNumberDO>()
                .eq(ErpSerialNumberDO::getProductId, productId)
                .eq(ErpSerialNumberDO::getWarehouseId, warehouseId)
                .eq(ErpSerialNumberDO::getStatus, ErpSerialStatusEnum.IN_STOCK.getStatus())
                .orderByAsc(ErpSerialNumberDO::getId));
    }

}
