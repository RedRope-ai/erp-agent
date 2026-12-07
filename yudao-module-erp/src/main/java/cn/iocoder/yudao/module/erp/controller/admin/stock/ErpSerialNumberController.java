package cn.iocoder.yudao.module.erp.controller.admin.stock;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.collection.MapUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.product.ErpProductRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.serial.ErpSerialNumberPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.serial.ErpSerialNumberRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpSerialNumberDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpSerialNumberService;
import cn.iocoder.yudao.module.erp.service.stock.ErpWarehouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;

@Tag(name = "管理后台 - ERP 序列号")
@RestController
@RequestMapping("/erp/serial-number")
@Validated
public class ErpSerialNumberController {

    @Resource
    private ErpSerialNumberService serialNumberService;
    @Resource
    private ErpProductService productService;
    @Resource
    private ErpWarehouseService warehouseService;

    @GetMapping("/in-stock-list")
    @Operation(summary = "获得在库序列号列表")
    @PreAuthorize("@ss.hasPermission('erp:sale-out:query') or @ss.hasPermission('erp:purchase-in:query') or @ss.hasPermission('erp:stock:query') or @ss.hasPermission('erp:serial-number:query')")
    public CommonResult<List<ErpSerialNumberRespVO>> getSerialNumberInStockList(
            @Parameter(description = "产品编号", required = true) @RequestParam("productId") Long productId,
            @Parameter(description = "仓库编号", required = true) @RequestParam("warehouseId") Long warehouseId) {
        return success(BeanUtils.toBean(serialNumberService.getInStockList(productId, warehouseId),
                ErpSerialNumberRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得序列号分页")
    @PreAuthorize("@ss.hasPermission('erp:serial-number:query')")
    public CommonResult<PageResult<ErpSerialNumberRespVO>> getSerialNumberPage(
            @Valid ErpSerialNumberPageReqVO pageReqVO) {
        PageResult<ErpSerialNumberDO> pageResult = serialNumberService.getSerialNumberPage(pageReqVO);
        if (CollUtil.isEmpty(pageResult.getList())) {
            return success(PageResult.empty(pageResult.getTotal()));
        }
        Map<Long, ErpProductRespVO> productMap = productService.getProductVOMap(
                convertSet(pageResult.getList(), ErpSerialNumberDO::getProductId));
        Map<Long, ErpWarehouseDO> warehouseMap = warehouseService.getWarehouseMap(
                convertSet(pageResult.getList(), ErpSerialNumberDO::getWarehouseId));
        return success(BeanUtils.toBean(pageResult, ErpSerialNumberRespVO.class, serial -> {
            MapUtils.findAndThen(productMap, serial.getProductId(), product ->
                    serial.setProductName(product.getName()).setUnitName(product.getUnitName()));
            MapUtils.findAndThen(warehouseMap, serial.getWarehouseId(),
                    warehouse -> serial.setWarehouseName(warehouse.getName()));
        }));
    }

}
