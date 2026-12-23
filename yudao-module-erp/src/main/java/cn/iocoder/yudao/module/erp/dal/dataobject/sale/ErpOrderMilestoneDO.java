package cn.iocoder.yudao.module.erp.dal.dataobject.sale;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * ERP 直运订单跟单节点
 */
@TableName("erp_order_milestone")
@KeySequence("erp_order_milestone_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErpOrderMilestoneDO extends BaseDO {

    @TableId
    private Long id;
    private Long saleOrderId;
    /**
     * 节点编码
     *
     * 枚举 {@link cn.iocoder.yudao.module.erp.enums.sale.ErpOrderMilestoneNodeEnum}
     */
    private Integer nodeCode;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime planTime;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime actualTime;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
    private Integer sort;

}
