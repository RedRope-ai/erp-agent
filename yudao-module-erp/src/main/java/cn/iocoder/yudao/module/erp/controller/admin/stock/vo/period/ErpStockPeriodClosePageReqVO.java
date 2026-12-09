package cn.iocoder.yudao.module.erp.controller.admin.stock.vo.period;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Schema(description = "管理后台 - ERP 期间关账分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class ErpStockPeriodClosePageReqVO extends PageParam {

    @Schema(description = "期间，yyyy-MM", example = "2026-12")
    private String period;

    @Schema(description = "是否已关账", example = "true")
    private Boolean closed;

}
