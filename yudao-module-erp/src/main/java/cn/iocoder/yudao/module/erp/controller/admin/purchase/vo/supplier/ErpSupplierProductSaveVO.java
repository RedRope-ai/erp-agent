package cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 供应商供货产品 Request VO")
@Data
public class ErpSupplierProductSaveVO {

    @Schema(description = "产品编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "4001")
    @NotNull(message = "产品编号不能为空")
    private Long productId;

    @Schema(description = "协议价，为空表示未约定", example = "17.50")
    @DecimalMin(value = "0", message = "协议价不能小于 0")
    private BigDecimal supplyPrice;
}
