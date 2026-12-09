package cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 收发存汇总 Response VO")
@Data
public class ErpStockInOutRespVO {

    @Schema(description = "产品编号")
    private Long productId;
    @Schema(description = "产品名称")
    private String productName;
    @Schema(description = "仓库编号")
    private Long warehouseId;
    @Schema(description = "仓库名称")
    private String warehouseName;
    @Schema(description = "期初")
    private BigDecimal openingCount;
    @Schema(description = "本期入")
    private BigDecimal inCount;
    @Schema(description = "本期出")
    private BigDecimal outCount;
    @Schema(description = "期末")
    private BigDecimal closingCount;

}
