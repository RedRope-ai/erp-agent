package cn.iocoder.yudao.module.erp.controller.admin.stock.vo.serial;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Schema(description = "管理后台 - ERP 序列号分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ErpSerialNumberPageReqVO extends PageParam {

    @Schema(description = "产品编号", example = "19614")
    private Long productId;

    @Schema(description = "仓库编号", example = "2802")
    private Long warehouseId;

    @Schema(description = "序列号", example = "SN202612070001")
    private String serialNo;

    @Schema(description = "批次号", example = "B20261207")
    private String batchNo;

    @Schema(description = "状态", example = "10")
    private Integer status;

}
