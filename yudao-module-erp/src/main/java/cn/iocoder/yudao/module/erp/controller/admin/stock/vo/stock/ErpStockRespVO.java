package cn.iocoder.yudao.module.erp.controller.admin.stock.vo.stock;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 库存 Response VO")
@Data
@ExcelIgnoreUnannotated
public class ErpStockRespVO {

    @Schema(description = "编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "17086")
    @ExcelProperty("编号")
    private Long id;

    @Schema(description = "产品编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "19614")
    private Long productId;

    @Schema(description = "仓库编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "2802")
    private Long warehouseId;

    @Schema(description = "现存量", requiredMode = Schema.RequiredMode.REQUIRED, example = "21935")
    @ExcelProperty("现存量")
    private BigDecimal count;

    @Schema(description = "预占数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @ExcelProperty("预占数量")
    private BigDecimal reservedCount;

    @Schema(description = "在途数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "5")
    @ExcelProperty("在途数量")
    private BigDecimal inTransitCount;

    @Schema(description = "可用量", requiredMode = Schema.RequiredMode.REQUIRED, example = "21925")
    @ExcelProperty("可用量")
    private BigDecimal available;

    @Schema(description = "单位成本", example = "15.00")
    @ExcelProperty("单位成本")
    private BigDecimal unitCost;

    // ========== 产品信息 ==========

    @Schema(description = "产品名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "苹果")
    @ExcelProperty("产品名称")
    private String productName;

    @Schema(description = "产品分类", requiredMode = Schema.RequiredMode.REQUIRED, example = "水果")
    @ExcelProperty("产品分类")
    private String categoryName;

    @Schema(description = "单位", requiredMode = Schema.RequiredMode.REQUIRED, example = "个")
    @ExcelProperty("单位")
    private String unitName;

    // ========== 仓库信息 ==========

    @Schema(description = "仓库名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "李四")
    @ExcelProperty("仓库名称")
    private String warehouseName;

}
