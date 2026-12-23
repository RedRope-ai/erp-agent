package cn.iocoder.yudao.module.erp.service.finance;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFinanceReceiptDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFinanceReceiptItemDO;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFinanceReceiptItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFinanceReceiptMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.common.ErpBizTypeEnum;
import cn.iocoder.yudao.module.erp.service.sale.ErpOrderMilestoneService;
import cn.iocoder.yudao.module.erp.service.sale.ErpSaleOrderService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 已收只统计已审核收款；审核后才把金额写回订单。
 */
public class ErpFinanceReceiptServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpFinanceReceiptServiceImpl receiptService;

    @Mock
    private ErpFinanceReceiptMapper financeReceiptMapper;
    @Mock
    private ErpFinanceReceiptItemMapper financeReceiptItemMapper;
    @Mock
    private ErpSaleOrderService saleOrderService;
    @Mock
    private ErpOrderMilestoneService milestoneService;
    @Mock
    private ErpSaleOutMapper saleOutMapper;

    @Test
    public void testApprove_countsApprovedReceiptOntoSaleOrder() {
        when(financeReceiptMapper.selectById(1L)).thenReturn(new ErpFinanceReceiptDO()
                .setId(1L).setStatus(ErpAuditStatus.PROCESS.getStatus()));
        when(financeReceiptMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.PROCESS.getStatus()), any()))
                .thenReturn(1);
        when(financeReceiptItemMapper.selectListByReceiptId(1L)).thenReturn(List.of(
                new ErpFinanceReceiptItemDO().setBizId(9L).setBizType(ErpBizTypeEnum.SALE_ORDER.getType())));
        // Mapper 已改为只 SUM status=20；草稿时这里应返回 0，审核后返回定金
        when(financeReceiptItemMapper.selectReceiptPriceSumByBizIdAndBizType(9L, ErpBizTypeEnum.SALE_ORDER.getType()))
                .thenReturn(new BigDecimal("300"));
        when(saleOrderService.getSaleOrder(9L)).thenReturn(null);

        receiptService.updateFinanceReceiptStatus(1L, ErpAuditStatus.APPROVE.getStatus());

        verify(saleOrderService).updateSaleOrderReceiptPrice(9L, new BigDecimal("300"));
    }

    @Test
    public void testUnapprove_clearsDraftFromSaleOrder() {
        when(financeReceiptMapper.selectById(1L)).thenReturn(new ErpFinanceReceiptDO()
                .setId(1L).setStatus(ErpAuditStatus.APPROVE.getStatus()));
        when(financeReceiptMapper.updateByIdAndStatus(eq(1L), eq(ErpAuditStatus.APPROVE.getStatus()), any()))
                .thenReturn(1);
        when(financeReceiptItemMapper.selectListByReceiptId(1L)).thenReturn(List.of(
                new ErpFinanceReceiptItemDO().setBizId(9L).setBizType(ErpBizTypeEnum.SALE_ORDER.getType())));
        when(financeReceiptItemMapper.selectReceiptPriceSumByBizIdAndBizType(9L, ErpBizTypeEnum.SALE_ORDER.getType()))
                .thenReturn(BigDecimal.ZERO);
        when(saleOrderService.getSaleOrder(9L)).thenReturn(null);

        receiptService.updateFinanceReceiptStatus(1L, ErpAuditStatus.PROCESS.getStatus());

        verify(saleOrderService).updateSaleOrderReceiptPrice(9L, BigDecimal.ZERO);
    }

}
