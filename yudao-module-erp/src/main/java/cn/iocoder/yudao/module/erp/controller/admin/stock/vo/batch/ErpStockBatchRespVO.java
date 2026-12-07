package cn.iocoder.yudao.module.erp.controller.admin.stock.vo.batch;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 库存批次 Response VO")
@Data
public class ErpStockBatchRespVO {

    @Schema(description = "编号")
    private Long id;
    @Schema(description = "产品编号")
    private Long productId;
    @Schema(description = "仓库编号")
    private Long warehouseId;
    @Schema(description = "批次号")
    private String batchNo;
    @Schema(description = "批次现存量")
    private BigDecimal count;

    @Schema(description = "产品名称")
    private String productName;
    @Schema(description = "产品单位")
    private String unitName;
    @Schema(description = "仓库名称")
    private String warehouseName;

}
