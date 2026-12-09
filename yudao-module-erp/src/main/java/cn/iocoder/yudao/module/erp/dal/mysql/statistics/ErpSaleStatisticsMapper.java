package cn.iocoder.yudao.module.erp.dal.mysql.statistics;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ERP 销售统计 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ErpSaleStatisticsMapper {

    BigDecimal getSalePrice(@Param("beginTime") LocalDateTime beginTime,
                            @Param("endTime") LocalDateTime endTime);

    /**
     * 销售成本：已审核出库成本金额 − 已审核退货成本金额。
     */
    BigDecimal getSaleCost(@Param("beginTime") LocalDateTime beginTime,
                           @Param("endTime") LocalDateTime endTime);

}
