package cn.iocoder.yudao.module.erp.dal.mysql.stock;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.warehouse.ErpWarehousePageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

/**
 * ERP 仓库 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ErpWarehouseMapper extends BaseMapperX<ErpWarehouseDO> {

    default PageResult<ErpWarehouseDO> selectPage(ErpWarehousePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ErpWarehouseDO>()
                .likeIfPresent(ErpWarehouseDO::getName, reqVO.getName())
                .eqIfPresent(ErpWarehouseDO::getStatus, reqVO.getStatus())
                .orderByAsc(ErpWarehouseDO::getSort)
                .orderByAsc(ErpWarehouseDO::getId));
    }

    default ErpWarehouseDO selectByDefaultStatus() {
        return selectOne(ErpWarehouseDO::getDefaultStatus, true);
    }

    default ErpWarehouseDO selectDropshipWarehouse() {
        return selectOne(ErpWarehouseDO::getDropshipFlag, true);
    }

    default List<ErpWarehouseDO> selectListByStatus(Integer status) {
        return selectList(new LambdaQueryWrapperX<ErpWarehouseDO>()
                .eq(ErpWarehouseDO::getStatus, status)
                .orderByAsc(ErpWarehouseDO::getSort)
                .orderByAsc(ErpWarehouseDO::getId));
    }

    default ErpWarehouseDO selectByName(String name) {
        return selectFirstOne(ErpWarehouseDO::getName, name);
    }

    default List<ErpWarehouseDO> selectListByNames(Collection<String> names) {
        return selectList(ErpWarehouseDO::getName, names);
    }

    default Long selectMaxSort() {
        List<Object> values = selectObjs(new QueryWrapper<ErpWarehouseDO>().select("MAX(sort)"));
        Object value = values == null || values.isEmpty() ? null : values.get(0);
        return value == null ? 0L : ((Number) value).longValue();
    }

}