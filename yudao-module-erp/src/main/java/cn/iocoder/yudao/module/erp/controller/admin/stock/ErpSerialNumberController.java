package cn.iocoder.yudao.module.erp.controller.admin.stock;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.serial.ErpSerialNumberRespVO;
import cn.iocoder.yudao.module.erp.service.stock.ErpSerialNumberService;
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

@Tag(name = "管理后台 - ERP 序列号")
@RestController
@RequestMapping("/erp/serial-number")
@Validated
public class ErpSerialNumberController {

    @Resource
    private ErpSerialNumberService serialNumberService;

    @GetMapping("/in-stock-list")
    @Operation(summary = "获得在库序列号列表")
    @PreAuthorize("@ss.hasPermission('erp:sale-out:query') or @ss.hasPermission('erp:purchase-in:query') or @ss.hasPermission('erp:stock:query')")
    public CommonResult<List<ErpSerialNumberRespVO>> getSerialNumberInStockList(
            @Parameter(description = "产品编号", required = true) @RequestParam("productId") Long productId,
            @Parameter(description = "仓库编号", required = true) @RequestParam("warehouseId") Long warehouseId) {
        return success(BeanUtils.toBean(serialNumberService.getInStockList(productId, warehouseId),
                ErpSerialNumberRespVO.class));
    }

}
