package cn.iocoder.yudao.module.erp.dal.mysql.sale;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.customer.ErpCustomerPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpCustomerDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * ERP 客户 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ErpCustomerMapper extends BaseMapperX<ErpCustomerDO> {

    default PageResult<ErpCustomerDO> selectPage(ErpCustomerPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ErpCustomerDO>()
                .likeIfPresent(ErpCustomerDO::getName, reqVO.getName())
                .eqIfPresent(ErpCustomerDO::getMobile, reqVO.getMobile())
                .eqIfPresent(ErpCustomerDO::getTelephone, reqVO.getTelephone())
                .orderByAsc(ErpCustomerDO::getSort)
                .orderByAsc(ErpCustomerDO::getId));
    }

    default List<ErpCustomerDO> selectListByStatus(Integer status) {
        return selectList(new LambdaQueryWrapperX<ErpCustomerDO>()
                .eq(ErpCustomerDO::getStatus, status)
                .orderByAsc(ErpCustomerDO::getSort)
                .orderByAsc(ErpCustomerDO::getId));
    }

    default ErpCustomerDO selectByName(String name) {
        return selectFirstOne(ErpCustomerDO::getName, name);
    }

    default Integer selectMaxSort() {
        List<Object> values = selectObjs(new QueryWrapper<ErpCustomerDO>().select("MAX(sort)"));
        Object value = values == null || values.isEmpty() ? null : values.get(0);
        return value == null ? 0 : ((Number) value).intValue();
    }

}