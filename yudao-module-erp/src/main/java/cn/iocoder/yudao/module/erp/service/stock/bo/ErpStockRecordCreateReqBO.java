package cn.iocoder.yudao.module.erp.service.stock.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 库存明细的创建 Request BO
 *
 * @author 芋道源码
 */
@Data
@NoArgsConstructor
public class ErpStockRecordCreateReqBO {

    /**
     * 产品编号
     */
    @NotNull(message = "产品编号不能为空")
    private Long productId;
    /**
     * 仓库编号
     */
    @NotNull(message = "仓库编号不能为空")
    private Long warehouseId;
    /**
     * 出入库数量
     *
     * 正数，表示入库；负数，表示出库
     */
    @NotNull(message = "出入库数量不能为空")
    private BigDecimal count;

    /**
     * 业务类型
     */
    @NotNull(message = "业务类型不能为空")
    private Integer bizType;
    /**
     * 业务编号
     */
    @NotNull(message = "业务编号不能为空")
    private Long bizId;
    /**
     * 业务项编号
     */
    @NotNull(message = "业务项编号不能为空")
    private Long bizItemId;
    /**
     * 业务单号
     */
    @NotNull(message = "业务单号不能为空")
    private String bizNo;
    /**
     * 批次号
     */
    private String batchNo;
    /**
     * 本次单位成本。入库时传入则做移动加权；出库可空，由库存服务回填出库前单价。
     */
    private BigDecimal costPrice;
    /**
     * 本次成本金额
     */
    private BigDecimal costAmount;

    public ErpStockRecordCreateReqBO(Long productId, Long warehouseId, BigDecimal count,
                                     Integer bizType, Long bizId, Long bizItemId, String bizNo) {
        this.productId = productId;
        this.warehouseId = warehouseId;
        this.count = count;
        this.bizType = bizType;
        this.bizId = bizId;
        this.bizItemId = bizItemId;
        this.bizNo = bizNo;
    }

    public ErpStockRecordCreateReqBO fillCost(ErpStockCostSnapshot snapshot) {
        if (snapshot != null) {
            this.costPrice = snapshot.getCostPrice();
            this.costAmount = snapshot.getCostAmount();
        }
        return this;
    }

}
