package cn.iocoder.yudao.module.erp.dal.mysql.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierProductDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * ERP 供应商供货产品 Mapper
 */
@Mapper
public interface ErpSupplierProductMapper extends BaseMapperX<ErpSupplierProductDO> {

    default List<ErpSupplierProductDO> selectListBySupplierId(Long supplierId) {
        return selectList(new LambdaQueryWrapperX<ErpSupplierProductDO>()
                .eq(ErpSupplierProductDO::getSupplierId, supplierId));
    }

    default List<ErpSupplierProductDO> selectListByProductId(Long productId) {
        return selectList(new LambdaQueryWrapperX<ErpSupplierProductDO>()
                .eq(ErpSupplierProductDO::getProductId, productId));
    }

    default List<ErpSupplierProductDO> selectListBySupplierIds(Collection<Long> supplierIds) {
        if (CollUtil.isEmpty(supplierIds)) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<ErpSupplierProductDO>()
                .in(ErpSupplierProductDO::getSupplierId, supplierIds));
    }

    /**
     * 物理删除，不走逻辑删除，避免唯一索引冲突
     */
    @Delete("DELETE FROM erp_supplier_product WHERE supplier_id = #{supplierId}")
    int deleteBySupplierIdPhysical(@Param("supplierId") Long supplierId);

    /**
     * 按产品批量失效，产品删除时清理
     */
    @Delete("DELETE FROM erp_supplier_product WHERE product_id = #{productId}")
    int deleteByProductIdPhysical(@Param("productId") Long productId);

}
