package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockPeriodCloseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockPeriodCloseMapper;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_ALREADY_CLOSED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_CLOSED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_HAS_UNAPPROVED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_NOT_CLOSED;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ErpStockPeriodCloseServiceImpl} 的单元测试类
 */
public class ErpStockPeriodCloseServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpStockPeriodCloseServiceImpl periodCloseService;

    @Mock
    private ErpStockPeriodCloseMapper periodCloseMapper;
    @Mock
    private ErpUnapprovedBillScanner unapprovedBillScanner;

    @Test
    public void testClosePeriod_insertsWhenAbsent() {
        when(unapprovedBillScanner.listLabels(any(), any())).thenReturn(List.of());
        when(periodCloseMapper.selectByPeriod("2026-12")).thenReturn(null);

        periodCloseService.closePeriod("2026-12");

        verify(periodCloseMapper).insert(isA(ErpStockPeriodCloseDO.class));
    }

    @Test
    public void testClosePeriod_alreadyClosed() {
        when(unapprovedBillScanner.listLabels(any(), any())).thenReturn(List.of());
        when(periodCloseMapper.selectByPeriod("2026-12"))
                .thenReturn(new ErpStockPeriodCloseDO().setPeriod("2026-12").setClosed(true));

        assertServiceException(() -> periodCloseService.closePeriod("2026-12"),
                STOCK_PERIOD_ALREADY_CLOSED, "2026-12");
        verify(periodCloseMapper, never()).insert(isA(ErpStockPeriodCloseDO.class));
    }

    @Test
    public void testClosePeriod_invalidFormat() {
        assertServiceException(() -> periodCloseService.closePeriod("202612"), STOCK_PERIOD_INVALID);
    }

    @Test
    public void testOpenPeriod_notClosed() {
        when(periodCloseMapper.selectByPeriod("2026-12")).thenReturn(null);
        assertServiceException(() -> periodCloseService.openPeriod("2026-12"),
                STOCK_PERIOD_NOT_CLOSED, "2026-12");
    }

    @Test
    public void testValidateBizTimeOpen_closedMonthBlocked() {
        when(periodCloseMapper.selectByPeriod("2026-11"))
                .thenReturn(new ErpStockPeriodCloseDO().setPeriod("2026-11").setClosed(true));

        assertServiceException(
                () -> periodCloseService.validateBizTimeOpen(LocalDateTime.of(2026, 11, 8, 10, 0)),
                STOCK_PERIOD_CLOSED, "2026-11");
    }

    @Test
    public void testClosePeriod_unapprovedBlocked() {
        when(unapprovedBillScanner.listLabels(any(), any()))
                .thenReturn(List.of("销售出库XSCK001", "采购入库CGRK002"));

        assertServiceException(() -> periodCloseService.closePeriod("2026-12"),
                STOCK_PERIOD_HAS_UNAPPROVED, 2, "销售出库XSCK001、采购入库CGRK002");
        verify(periodCloseMapper, never()).insert(isA(ErpStockPeriodCloseDO.class));
    }

    @Test
    public void testValidateBizTimeOpen_openMonthPasses() {
        when(periodCloseMapper.selectByPeriod("2026-12")).thenReturn(null);
        periodCloseService.validateBizTimeOpen(LocalDateTime.of(2026, 12, 8, 10, 0));
        verify(periodCloseMapper).selectByPeriod("2026-12");
    }

}
