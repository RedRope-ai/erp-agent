package cn.iocoder.yudao.module.erp.dal.mysql.purchase;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * ERP 供应商 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ErpSupplierMapper extends BaseMapperX<ErpSupplierDO> {

    default PageResult<ErpSupplierDO> selectPage(ErpSupplierPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ErpSupplierDO>()
                .likeIfPresent(ErpSupplierDO::getName, reqVO.getName())
                .likeIfPresent(ErpSupplierDO::getMobile, reqVO.getMobile())
                .likeIfPresent(ErpSupplierDO::getTelephone, reqVO.getTelephone())
                .eqIfPresent(ErpSupplierDO::getSupplierType, reqVO.getSupplierType())
                .orderByAsc(ErpSupplierDO::getSort)
                .orderByAsc(ErpSupplierDO::getId));
    }

    default List<ErpSupplierDO> selectListByStatus(Integer status) {
        return selectList(new LambdaQueryWrapperX<ErpSupplierDO>()
                .eq(ErpSupplierDO::getStatus, status)
                .orderByAsc(ErpSupplierDO::getSort)
                .orderByAsc(ErpSupplierDO::getId));
    }

    default ErpSupplierDO selectByName(String name) {
        return selectFirstOne(ErpSupplierDO::getName, name);
    }

    default Integer selectMaxSort() {
        List<Object> values = selectObjs(new QueryWrapper<ErpSupplierDO>().select("MAX(sort)"));
        Object value = values == null || values.isEmpty() ? null : values.get(0);
        return value == null ? 0 : ((Number) value).intValue();
    }

}