package cn.iocoder.yudao.module.erp.dal.mysql.sale;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpOrderMilestoneDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

@Mapper
public interface ErpOrderMilestoneMapper extends BaseMapperX<ErpOrderMilestoneDO> {

    default List<ErpOrderMilestoneDO> selectListBySaleOrderId(Long saleOrderId) {
        return selectList(new LambdaQueryWrapperX<ErpOrderMilestoneDO>()
                .eq(ErpOrderMilestoneDO::getSaleOrderId, saleOrderId)
                .orderByAsc(ErpOrderMilestoneDO::getSort)
                .orderByAsc(ErpOrderMilestoneDO::getId));
    }

    default List<ErpOrderMilestoneDO> selectListBySaleOrderIds(Collection<Long> saleOrderIds) {
        return selectList(new LambdaQueryWrapperX<ErpOrderMilestoneDO>()
                .in(ErpOrderMilestoneDO::getSaleOrderId, saleOrderIds)
                .orderByAsc(ErpOrderMilestoneDO::getSort)
                .orderByAsc(ErpOrderMilestoneDO::getId));
    }

    default ErpOrderMilestoneDO selectBySaleOrderIdAndNode(Long saleOrderId, Integer nodeCode) {
        return selectOne(ErpOrderMilestoneDO::getSaleOrderId, saleOrderId,
                ErpOrderMilestoneDO::getNodeCode, nodeCode);
    }

}
