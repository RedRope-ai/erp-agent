package cn.iocoder.yudao.module.erp.controller.admin.stock;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.batch.ErpStockBatchRespVO;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockBatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - ERP 库存批次")
@RestController
@RequestMapping("/erp/stock-batch")
@Validated
public class ErpStockBatchController {

    @Resource
    private ErpStockBatchService stockBatchService;

    @GetMapping("/simple-list")
    @Operation(summary = "获得在库批次列表")
    @PreAuthorize("@ss.hasPermission('erp:sale-out:query') or @ss.hasPermission('erp:purchase-in:query') or @ss.hasPermission('erp:stock:query')")
    public CommonResult<List<ErpStockBatchRespVO>> getStockBatchSimpleList(
            @Parameter(description = "产品编号", required = true) @RequestParam("productId") Long productId,
            @Parameter(description = "仓库编号", required = true) @RequestParam("warehouseId") Long warehouseId) {
        return success(BeanUtils.toBean(stockBatchService.getInStockList(productId, warehouseId),
                ErpStockBatchRespVO.class));
    }

}
