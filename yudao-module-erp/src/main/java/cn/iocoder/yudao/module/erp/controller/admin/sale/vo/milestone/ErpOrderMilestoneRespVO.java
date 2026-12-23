package cn.iocoder.yudao.module.erp.controller.admin.sale.vo.milestone;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - ERP 跟单节点 Response VO")
@Data
public class ErpOrderMilestoneRespVO {

    @Schema(description = "编号")
    private Long id;
    @Schema(description = "销售订单编号")
    private Long saleOrderId;
    @Schema(description = "节点编码")
    private Integer nodeCode;
    @Schema(description = "计划时间")
    private LocalDateTime planTime;
    @Schema(description = "实际时间")
    private LocalDateTime actualTime;
    @Schema(description = "备注")
    private String remark;
    @Schema(description = "排序")
    private Integer sort;
    @Schema(description = "是否逾期：计划早于今天且实际为空")
    private Boolean overdue;

}
