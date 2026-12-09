package cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 库存预警 Response VO")
@Data
public class ErpStockWarningRespVO {

    @Schema(description = "产品编号")
    private Long productId;
    @Schema(description = "产品名称")
    private String productName;
    @Schema(description = "单位名称")
    private String unitName;
    @Schema(description = "安全库存")
    private BigDecimal minStock;
    @Schema(description = "现存量合计")
    private BigDecimal count;
    @Schema(description = "可用量合计")
    private BigDecimal available;
    @Schema(description = "缺口 = 安全库存 - 现存量")
    private BigDecimal shortage;

}
