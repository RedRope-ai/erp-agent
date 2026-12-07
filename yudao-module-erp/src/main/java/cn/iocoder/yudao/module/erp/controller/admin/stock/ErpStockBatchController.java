package cn.iocoder.yudao.module.erp.controller.admin.stock;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.collection.MapUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.product.ErpProductRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.batch.ErpStockBatchPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.batch.ErpStockBatchRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockBatchDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockBatchService;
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

@Tag(name = "管理后台 - ERP 库存批次")
@RestController
@RequestMapping("/erp/stock-batch")
@Validated
public class ErpStockBatchController {

    @Resource
    private ErpStockBatchService stockBatchService;
    @Resource
    private ErpProductService productService;
    @Resource
    private ErpWarehouseService warehouseService;

    @GetMapping("/simple-list")
    @Operation(summary = "获得在库批次列表")
    @PreAuthorize("@ss.hasPermission('erp:sale-out:query') or @ss.hasPermission('erp:purchase-in:query') or @ss.hasPermission('erp:stock:query') or @ss.hasPermission('erp:stock-batch:query')")
    public CommonResult<List<ErpStockBatchRespVO>> getStockBatchSimpleList(
            @Parameter(description = "产品编号", required = true) @RequestParam("productId") Long productId,
            @Parameter(description = "仓库编号", required = true) @RequestParam("warehouseId") Long warehouseId) {
        return success(BeanUtils.toBean(stockBatchService.getInStockList(productId, warehouseId),
                ErpStockBatchRespVO.class));
    }

    @GetMapping("/page")
    @Operation(summary = "获得库存批次分页")
    @PreAuthorize("@ss.hasPermission('erp:stock-batch:query')")
    public CommonResult<PageResult<ErpStockBatchRespVO>> getStockBatchPage(@Valid ErpStockBatchPageReqVO pageReqVO) {
        PageResult<ErpStockBatchDO> pageResult = stockBatchService.getStockBatchPage(pageReqVO);
        if (CollUtil.isEmpty(pageResult.getList())) {
            return success(PageResult.empty(pageResult.getTotal()));
        }
        Map<Long, ErpProductRespVO> productMap = productService.getProductVOMap(
                convertSet(pageResult.getList(), ErpStockBatchDO::getProductId));
        Map<Long, ErpWarehouseDO> warehouseMap = warehouseService.getWarehouseMap(
                convertSet(pageResult.getList(), ErpStockBatchDO::getWarehouseId));
        return success(BeanUtils.toBean(pageResult, ErpStockBatchRespVO.class, batch -> {
            MapUtils.findAndThen(productMap, batch.getProductId(), product ->
                    batch.setProductName(product.getName()).setUnitName(product.getUnitName()));
            MapUtils.findAndThen(warehouseMap, batch.getWarehouseId(),
                    warehouse -> batch.setWarehouseName(warehouse.getName()));
        }));
    }

}
