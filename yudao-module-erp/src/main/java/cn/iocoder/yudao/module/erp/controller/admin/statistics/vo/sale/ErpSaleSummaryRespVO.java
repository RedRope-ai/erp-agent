package cn.iocoder.yudao.module.erp.controller.admin.statistics.vo.sale;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 销售全局统计 Response VO")
@Data
public class ErpSaleSummaryRespVO {

    @Schema(description = "今日销售金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private BigDecimal todayPrice;

    @Schema(description = "昨日销售金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "888")
    private BigDecimal yesterdayPrice;

    @Schema(description = "本月销售金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private BigDecimal monthPrice;

    @Schema(description = "今年销售金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "88888")
    private BigDecimal yearPrice;

    @Schema(description = "今日销售成本", requiredMode = Schema.RequiredMode.REQUIRED, example = "800")
    private BigDecimal todayCost;

    @Schema(description = "今日毛利", requiredMode = Schema.RequiredMode.REQUIRED, example = "224")
    private BigDecimal todayProfit;

    @Schema(description = "昨日销售成本", requiredMode = Schema.RequiredMode.REQUIRED, example = "600")
    private BigDecimal yesterdayCost;

    @Schema(description = "昨日毛利", requiredMode = Schema.RequiredMode.REQUIRED, example = "288")
    private BigDecimal yesterdayProfit;

    @Schema(description = "本月销售成本", requiredMode = Schema.RequiredMode.REQUIRED, example = "800")
    private BigDecimal monthCost;

    @Schema(description = "本月毛利", requiredMode = Schema.RequiredMode.REQUIRED, example = "224")
    private BigDecimal monthProfit;

    @Schema(description = "今年销售成本", requiredMode = Schema.RequiredMode.REQUIRED, example = "60000")
    private BigDecimal yearCost;

    @Schema(description = "今年毛利", requiredMode = Schema.RequiredMode.REQUIRED, example = "28888")
    private BigDecimal yearProfit;

}
