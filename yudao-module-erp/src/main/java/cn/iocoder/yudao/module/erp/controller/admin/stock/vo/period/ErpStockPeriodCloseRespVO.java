package cn.iocoder.yudao.module.erp.controller.admin.stock.vo.period;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - ERP 期间关账 Response VO")
@Data
public class ErpStockPeriodCloseRespVO {

    @Schema(description = "编号")
    private Long id;

    @Schema(description = "期间，yyyy-MM", example = "2026-12")
    private String period;

    @Schema(description = "是否已关账")
    private Boolean closed;

    @Schema(description = "关账时间")
    private LocalDateTime closedTime;

    @Schema(description = "关账人")
    private Long closedBy;

    @Schema(description = "关账人名称")
    private String closedByName;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

}
