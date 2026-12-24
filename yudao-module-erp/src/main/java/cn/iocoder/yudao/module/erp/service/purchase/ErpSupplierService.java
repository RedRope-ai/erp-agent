package cn.iocoder.yudao.module.erp.service.purchase;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierImportExcelVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierProductRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.common.vo.ErpImportRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierProductDO;
import jakarta.validation.Valid;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;

/**
 * ERP 供应商 Service 接口
 *
 * @author 芋道源码
 */
public interface ErpSupplierService {

    /**
     * 创建供应商
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createSupplier(@Valid ErpSupplierSaveReqVO createReqVO);

    /**
     * 更新供应商
     *
     * @param updateReqVO 更新信息
     */
    void updateSupplier(@Valid ErpSupplierSaveReqVO updateReqVO);

    /**
     * 删除供应商
     *
     * @param id 编号
     */
    void deleteSupplier(Long id);

    /**
     * 获得供应商
     *
     * @param id 编号
     * @return 供应商
     */
    ErpSupplierDO getSupplier(Long id);

    /**
     * 校验供应商
     *
     * @param id 编号
     * @return 供应商
     */
    ErpSupplierDO validateSupplier(Long id);

    /**
     * 获得供应商列表
     *
     * @param ids 编号列表
     * @return 供应商列表
     */
    List<ErpSupplierDO> getSupplierList(Collection<Long> ids);

    /**
     * 获得供应商 Map
     *
     * @param ids 编号列表
     * @return 供应商 Map
     */
    default Map<Long, ErpSupplierDO> getSupplierMap(Collection<Long> ids) {
        return convertMap(getSupplierList(ids), ErpSupplierDO::getId);
    }

    /**
     * 获得供应商分页
     *
     * @param pageReqVO 分页查询
     * @return 供应商分页
     */
    PageResult<ErpSupplierDO> getSupplierPage(ErpSupplierPageReqVO pageReqVO);

    /**
     * 获得指定状态的供应商列表
     *
     * @param status 状态
     * @return 供应商列表
     */
    List<ErpSupplierDO> getSupplierListByStatus(Integer status);

    /**
     * 导入供应商
     *
     * @param list           Excel 数据
     * @param updateSupport 是否支持更新已存在的供应商
     * @return 导入结果
     */
    ErpImportRespVO importSupplierList(List<ErpSupplierImportExcelVO> list, boolean updateSupport);

    /**
     * 获得供应商供货产品列表
     *
     * @param supplierId 供应商编号
     * @return 供货产品列表
     */
    List<ErpSupplierProductDO> getSupplierProductList(Long supplierId);

    /**
     * 校验供应商存在，不停用状态
     */
    void validateSupplierExists(Long id);

    /**
     * 获得供应商的供货产品明细，已删除或停用的产品跳过
     */
    List<ErpSupplierProductRespVO> getSupplierProductDetailList(Long supplierId);

    /**
     * 批量统计每个供应商的供货产品数量，没有配置的不在返回结果里
     */
    Map<Long, Integer> getSupplierProductCountMap(Collection<Long> supplierIds);

    /**
     * 按产品查启用中的供货供应商。产品未维护任何供货关系时返回空列表，不回落成全量供应商。
     */
    List<ErpSupplierDO> getEnabledSuppliersByProductId(Long productId);

    /**
     * 获得下一个排序值（当前最大排序 + 1；无记录时为 1）
     */
    Integer getNextSort();

}