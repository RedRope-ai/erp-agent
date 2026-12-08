package cn.iocoder.yudao.module.erp.service.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierImportExcelVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.common.vo.ErpImportRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierProductDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpSupplierProductMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;

/**
 * ERP 供应商 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ErpSupplierServiceImpl implements ErpSupplierService {

    @Resource
    private ErpSupplierMapper supplierMapper;
    @Resource
    private ErpSupplierProductMapper supplierProductMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSupplier(ErpSupplierSaveReqVO createReqVO) {
        ErpSupplierDO supplier = BeanUtils.toBean(createReqVO, ErpSupplierDO.class);
        supplierMapper.insert(supplier);
        saveSupplierProducts(supplier.getId(), createReqVO.getProductIds());
        return supplier.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSupplier(ErpSupplierSaveReqVO updateReqVO) {
        // 校验存在
        validateSupplierExists(updateReqVO.getId());
        // 更新
        ErpSupplierDO updateObj = BeanUtils.toBean(updateReqVO, ErpSupplierDO.class);
        supplierMapper.updateById(updateObj);
        // productIds 为 null 表示不修改关系，为空数组表示清空
        if (updateReqVO.getProductIds() != null) {
            saveSupplierProducts(updateReqVO.getId(), updateReqVO.getProductIds());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSupplier(Long id) {
        // 校验存在
        validateSupplierExists(id);
        supplierProductMapper.deleteBySupplierIdPhysical(id);
        supplierMapper.deleteById(id);
    }

    @Override
    public List<ErpSupplierProductDO> getSupplierProductList(Long supplierId) {
        return supplierProductMapper.selectListBySupplierId(supplierId);
    }

    /**
     * 整表替换供货关系。同一产品保留原协议价，避免表单只提交 productIds 时把演示价冲掉。
     */
    private void saveSupplierProducts(Long supplierId, List<Long> productIds) {
        Map<Long, ErpSupplierProductDO> oldMap = convertMap(
                supplierProductMapper.selectListBySupplierId(supplierId), ErpSupplierProductDO::getProductId);
        supplierProductMapper.deleteBySupplierIdPhysical(supplierId);
        if (CollUtil.isEmpty(productIds)) {
            return;
        }
        productIds.stream().filter(Objects::nonNull).distinct().forEach(productId -> {
            ErpSupplierProductDO old = oldMap.get(productId);
            supplierProductMapper.insert(ErpSupplierProductDO.builder()
                    .supplierId(supplierId)
                    .productId(productId)
                    .supplyPrice(old != null ? old.getSupplyPrice() : null)
                    .remark(old != null ? old.getRemark() : null)
                    .build());
        });
    }

    private void validateSupplierExists(Long id) {
        if (supplierMapper.selectById(id) == null) {
            throw exception(SUPPLIER_NOT_EXISTS);
        }
    }

    @Override
    public ErpSupplierDO getSupplier(Long id) {
        return supplierMapper.selectById(id);
    }

    @Override
    public ErpSupplierDO validateSupplier(Long id) {
        ErpSupplierDO supplier = supplierMapper.selectById(id);
        if (supplier == null) {
            throw exception(SUPPLIER_NOT_EXISTS);
        }
        if (CommonStatusEnum.isDisable(supplier.getStatus())) {
            throw exception(SUPPLIER_NOT_ENABLE, supplier.getName());
        }
        return supplier;
    }

    @Override
    public List<ErpSupplierDO> getSupplierList(Collection<Long> ids) {
        return supplierMapper.selectByIds(ids);
    }

    @Override
    public PageResult<ErpSupplierDO> getSupplierPage(ErpSupplierPageReqVO pageReqVO) {
        return supplierMapper.selectPage(pageReqVO);
    }

    @Override
    public List<ErpSupplierDO> getSupplierListByStatus(Integer status) {
        return supplierMapper.selectListByStatus(status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErpImportRespVO importSupplierList(List<ErpSupplierImportExcelVO> importList, boolean updateSupport) {
        // 1. 参数校验
        if (CollUtil.isEmpty(importList)) {
            throw exception(ERP_IMPORT_LIST_IS_EMPTY);
        }

        // 2. 遍历，逐个创建或更新；单行失败不影响后续行（逐行等值查询，避免 IN 条件超过 1000 条）
        ErpImportRespVO respVO = ErpImportRespVO.builder()
                .createNames(new ArrayList<>()).updateNames(new ArrayList<>())
                .failureNames(new LinkedHashMap<>()).build();
        for (int i = 0; i < importList.size(); i++) {
            ErpSupplierImportExcelVO item = importList.get(i);
            String name = StrUtil.trimToEmpty(item.getName());
            String key = StrUtil.isNotBlank(name) ? name : "第" + (i + 1) + "行";
            try {
                // 3.1 校验必填字段
                if (StrUtil.isBlank(name)) {
                    respVO.getFailureNames().put(key, "供应商名称不能为空");
                    continue;
                }
                // 3.2 状态为空时默认启用
                if (item.getStatus() == null) {
                    item.setStatus(CommonStatusEnum.ENABLE.getStatus());
                }
                ErpSupplierSaveReqVO saveReqVO = BeanUtils.toBean(item, ErpSupplierSaveReqVO.class);
                saveReqVO.setName(name);
                // 3.3 判断创建 or 更新
                ErpSupplierDO existSupplier = supplierMapper.selectByName(name);
                if (existSupplier != null) {
                    if (!updateSupport) {
                        respVO.getFailureNames().put(key, "供应商已存在");
                        continue;
                    }
                    saveReqVO.setId(existSupplier.getId());
                    updateSupplier(saveReqVO);
                    respVO.getUpdateNames().add(name);
                } else {
                    createSupplier(saveReqVO);
                    respVO.getCreateNames().add(name);
                }
            } catch (ServiceException ex) {
                respVO.getFailureNames().put(key, ex.getMessage());
            }
        }
        return respVO;
    }

}
