package cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 供应商供货产品 Response VO")
@Data
public class ErpSupplierProductRespVO {

    @Schema(description = "产品编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "4006")
    private Long productId;

    @Schema(description = "产品名称", example = "A4 复印纸 70g 500张")
    private String productName;

    @Schema(description = "产品条码", example = "SP007")
    private String barCode;

    @Schema(description = "规格", example = "500张/包")
    private String standard;

    @Schema(description = "单位名称", example = "包")
    private String unitName;

    @Schema(description = "分类名称", example = "办公用品")
    private String categoryName;

    @Schema(description = "协议供货价，为空表示按档案采购价", example = "17.50")
    private BigDecimal supplyPrice;

    @Schema(description = "产品档案采购价", example = "18.00")
    private BigDecimal purchasePrice;

    @Schema(description = "产品档案销售价", example = "26.00")
    private BigDecimal salePrice;

    @Schema(description = "是否启用批次管理")
    private Boolean batchEnabled;

    @Schema(description = "是否启用序列号管理")
    private Boolean serialEnabled;

    @Schema(description = "备注")
    private String remark;

}
