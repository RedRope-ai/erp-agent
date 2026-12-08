package cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 供应商供货产品明细 Response VO")
@Data
public class ErpSupplierProductItemVO {

    @Schema(description = "产品编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "4001")
    private Long productId;

    @Schema(description = "协议价，为空表示未约定", example = "17.50")
    private BigDecimal supplyPrice;
}
