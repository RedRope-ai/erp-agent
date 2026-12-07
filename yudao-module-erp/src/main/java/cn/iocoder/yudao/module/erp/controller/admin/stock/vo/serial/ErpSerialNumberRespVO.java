package cn.iocoder.yudao.module.erp.controller.admin.stock.vo.serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - ERP 序列号 Response VO")
@Data
public class ErpSerialNumberRespVO {

    @Schema(description = "编号")
    private Long id;
    @Schema(description = "序列号")
    private String serialNo;
    @Schema(description = "产品编号")
    private Long productId;
    @Schema(description = "仓库编号")
    private Long warehouseId;
    @Schema(description = "批次号")
    private String batchNo;
    @Schema(description = "状态")
    private Integer status;

}
