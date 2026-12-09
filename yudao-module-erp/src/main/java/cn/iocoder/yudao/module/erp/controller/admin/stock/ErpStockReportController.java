package cn.iocoder.yudao.module.erp.controller.admin.stock;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockInOutReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockInOutRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockWarningRespVO;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - ERP 库存报表")
@RestController
@RequestMapping("/erp/stock-report")
@Validated
public class ErpStockReportController {

    @Resource
    private ErpStockReportService stockReportService;

    @GetMapping("/warning")
    @Operation(summary = "库存预警：现存量低于安全库存")
    @PreAuthorize("@ss.hasPermission('erp:stock-warning:query')")
    public CommonResult<List<ErpStockWarningRespVO>> getWarningList() {
        return success(stockReportService.getWarningList());
    }

    @GetMapping("/in-out")
    @Operation(summary = "收发存汇总：期初 + 本期入 - 本期出 = 期末")
    @PreAuthorize("@ss.hasPermission('erp:stock-report:query')")
    public CommonResult<List<ErpStockInOutRespVO>> getInOutSummary(@Valid ErpStockInOutReqVO reqVO) {
        return success(stockReportService.getInOutSummary(reqVO));
    }

}
