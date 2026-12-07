package cn.iocoder.yudao.module.erp.dal.dataobject.stock;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.enums.stock.ErpSerialStatusEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

/**
 * ERP 序列号 DO
 */
@TableName("erp_serial_number")
@KeySequence("erp_serial_number_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErpSerialNumberDO extends BaseDO {

    @TableId
    private Long id;
    /**
     * 序列号
     */
    private String serialNo;
    /**
     * 产品编号
     *
     * 关联 {@link ErpProductDO#getId()}
     */
    private Long productId;
    /**
     * 仓库编号
     *
     * 关联 {@link ErpWarehouseDO#getId()}
     */
    private Long warehouseId;
    /**
     * 批次号
     */
    private String batchNo;
    /**
     * 状态
     *
     * 枚举 {@link ErpSerialStatusEnum}
     */
    private Integer status;
    /**
     * 最近业务类型
     */
    private Integer bizType;
    /**
     * 最近业务编号
     */
    private Long bizId;
    /**
     * 最近业务项编号
     */
    private Long bizItemId;

}
