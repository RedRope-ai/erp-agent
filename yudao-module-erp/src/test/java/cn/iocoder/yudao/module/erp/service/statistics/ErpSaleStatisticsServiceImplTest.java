package cn.iocoder.yudao.module.erp.service.statistics;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.mysql.statistics.ErpSaleStatisticsMapper;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * {@link ErpSaleStatisticsServiceImpl} 毛利 = 出库成交 − 出库成本，退货对冲。
 */
public class ErpSaleStatisticsServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpSaleStatisticsServiceImpl saleStatisticsService;

    @Mock
    private ErpSaleStatisticsMapper saleStatisticsMapper;

    @Test
    public void testGetSaleProfit_priceMinusCost() {
        LocalDateTime begin = LocalDateTime.of(2026, 12, 1, 0, 0);
        when(saleStatisticsMapper.getSalePrice(begin, null)).thenReturn(new BigDecimal("100"));
        when(saleStatisticsMapper.getSaleCost(begin, null)).thenReturn(new BigDecimal("40"));

        assertEquals(new BigDecimal("60"), saleStatisticsService.getSaleProfit(begin, null));
    }

    @Test
    public void testGetSaleProfit_nullTreatedAsZero() {
        LocalDateTime begin = LocalDateTime.of(2026, 12, 1, 0, 0);
        when(saleStatisticsMapper.getSalePrice(begin, null)).thenReturn(null);
        when(saleStatisticsMapper.getSaleCost(begin, null)).thenReturn(null);

        assertEquals(BigDecimal.ZERO, saleStatisticsService.getSaleProfit(begin, null));
    }

}
