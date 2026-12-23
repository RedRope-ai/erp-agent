package cn.iocoder.yudao.module.erp.controller.admin.sale.vo.milestone;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "管理后台 - ERP 跟单节点更新 Request VO")
@Data
public class ErpOrderMilestoneSaveReqVO {

    @Schema(description = "节点编号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "节点编号不能为空")
    private Long id;

    @Schema(description = "计划时间")
    private LocalDateTime planTime;

    @Schema(description = "实际时间")
    private LocalDateTime actualTime;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "管理后台 - ERP 跟单节点批量更新 Request VO")
    @Data
    public static class Batch {
        @NotNull
        private List<ErpOrderMilestoneSaveReqVO> items;
    }

}
