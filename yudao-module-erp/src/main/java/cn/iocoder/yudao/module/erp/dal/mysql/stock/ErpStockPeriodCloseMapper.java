package cn.iocoder.yudao.module.erp.dal.mysql.stock;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.period.ErpStockPeriodClosePageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockPeriodCloseDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ErpStockPeriodCloseMapper extends BaseMapperX<ErpStockPeriodCloseDO> {

    default ErpStockPeriodCloseDO selectByPeriod(String period) {
        return selectOne(ErpStockPeriodCloseDO::getPeriod, period);
    }

    default PageResult<ErpStockPeriodCloseDO> selectPage(ErpStockPeriodClosePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ErpStockPeriodCloseDO>()
                .eqIfPresent(ErpStockPeriodCloseDO::getPeriod, reqVO.getPeriod())
                .eqIfPresent(ErpStockPeriodCloseDO::getClosed, reqVO.getClosed())
                .orderByDesc(ErpStockPeriodCloseDO::getPeriod));
    }

}
