package cn.iocoder.yudao.module.erp.dal.dataobject.stock;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * ERP 库存期间关账
 */
@TableName("erp_stock_period_close")
@KeySequence("erp_stock_period_close_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErpStockPeriodCloseDO extends BaseDO {

    @TableId
    private Long id;
    /**
     * 期间，yyyy-MM
     */
    private String period;
    /**
     * 是否已关账
     */
    private Boolean closed;
    /**
     * 关账时间
     */
    private LocalDateTime closedTime;
    /**
     * 关账人
     */
    private Long closedBy;

}
