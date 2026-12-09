package cn.iocoder.yudao.module.erp.service.statistics;

import cn.iocoder.yudao.module.erp.dal.mysql.statistics.ErpSaleStatisticsMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ERP 销售统计 Service 实现类
 *
 * @author 芋道源码
 */
@Service
public class ErpSaleStatisticsServiceImpl implements ErpSaleStatisticsService {

    @Resource
    private ErpSaleStatisticsMapper saleStatisticsMapper;

    @Override
    public BigDecimal getSalePrice(LocalDateTime beginTime, LocalDateTime endTime) {
        return nvl(saleStatisticsMapper.getSalePrice(beginTime, endTime));
    }

    @Override
    public BigDecimal getSaleCost(LocalDateTime beginTime, LocalDateTime endTime) {
        return nvl(saleStatisticsMapper.getSaleCost(beginTime, endTime));
    }

    @Override
    public BigDecimal getSaleProfit(LocalDateTime beginTime, LocalDateTime endTime) {
        return getSalePrice(beginTime, endTime).subtract(getSaleCost(beginTime, endTime));
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

}
