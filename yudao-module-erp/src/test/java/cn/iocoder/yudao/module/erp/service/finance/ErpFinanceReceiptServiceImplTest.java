package cn.iocoder.yudao.module.erp.service.finance;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFinanceReceiptDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFinanceReceiptItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutDO;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFinanceReceiptItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFinanceReceiptMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.common.ErpBizTypeEnum;
import cn.iocoder.yudao.module.erp.service.sale.ErpOrderMilestoneService;
import cn.iocoder.yudao.module.erp.service.sale.ErpSaleOrderService;
import cn.iocoder.yudao.module.erp.service.sale.ErpSaleOutService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FINANCE_RECEIPT_BIZ_SETTLED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FINANCE_RECEIPT_PRICE_EXCEED_UNPAID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.FINANCE_RECEIPT_PRICE_MUST_POSITIVE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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
    private ErpSaleOutService saleOutService;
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
                new ErpFinanceReceiptItemDO().setBizId(9L).setBizType(ErpBizTypeEnum.SALE_ORDER.getType())
                        .setReceiptPrice(new BigDecimal("300"))));
        // Mapper 已改为只 SUM status=20；草稿时这里应返回 0，审核后返回定金
        when(financeReceiptItemMapper.selectReceiptPriceSumByBizIdAndBizType(9L, ErpBizTypeEnum.SALE_ORDER.getType()))
                .thenReturn(new BigDecimal("300"));
        when(saleOrderService.getSaleOrder(9L)).thenReturn(null);
        when(saleOrderService.getUnpaidPrice(9L)).thenReturn(new BigDecimal("17200"));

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

    @Test
    public void testValidateReceiptNotExceedUnpaid_saleOutUsesOrderUnpaid() {
        when(saleOutService.getSaleOut(8L)).thenReturn(new ErpSaleOutDO().setId(8L).setOrderId(9L)
                .setTotalPrice(new BigDecimal("17500")).setReceiptPrice(BigDecimal.ZERO));
        when(saleOrderService.getUnpaidPrice(9L)).thenReturn(new BigDecimal("12250.00"));

        ErpFinanceReceiptItemDO item = new ErpFinanceReceiptItemDO()
                .setBizId(8L).setBizType(ErpBizTypeEnum.SALE_OUT.getType())
                .setReceiptPrice(new BigDecimal("17500"));
        assertServiceException(() -> receiptService.validateReceiptNotExceedUnpaid(List.of(item)),
                FINANCE_RECEIPT_PRICE_EXCEED_UNPAID, "17500.00", "12250.00");
    }

    @Test
    public void testValidateReceiptNotExceedUnpaid_balanceOk() {
        when(saleOutService.getSaleOut(8L)).thenReturn(new ErpSaleOutDO().setId(8L).setOrderId(9L));
        when(saleOrderService.getUnpaidPrice(9L)).thenReturn(new BigDecimal("12250"));

        receiptService.validateReceiptNotExceedUnpaid(List.of(new ErpFinanceReceiptItemDO()
                .setBizId(8L).setBizType(ErpBizTypeEnum.SALE_OUT.getType())
                .setReceiptPrice(new BigDecimal("12250"))));
    }

    @Test
    public void testApprove_blocksExceedUnpaid() {
        when(financeReceiptMapper.selectById(1L)).thenReturn(new ErpFinanceReceiptDO()
                .setId(1L).setStatus(ErpAuditStatus.PROCESS.getStatus()));
        when(financeReceiptItemMapper.selectListByReceiptId(1L)).thenReturn(List.of(
                new ErpFinanceReceiptItemDO().setBizId(8L).setBizType(ErpBizTypeEnum.SALE_OUT.getType())
                        .setReceiptPrice(new BigDecimal("17500"))));
        when(saleOutService.getSaleOut(8L)).thenReturn(new ErpSaleOutDO().setId(8L).setOrderId(9L));
        when(saleOrderService.getUnpaidPrice(9L)).thenReturn(new BigDecimal("12250"));

        assertServiceException(() -> receiptService.updateFinanceReceiptStatus(1L, ErpAuditStatus.APPROVE.getStatus()),
                FINANCE_RECEIPT_PRICE_EXCEED_UNPAID, "17500.00", "12250.00");
        verify(financeReceiptMapper, never()).updateByIdAndStatus(any(), any(), any());
    }

    @Test
    public void testValidateReceiptCollectable_zeroBlocked() {
        assertServiceException(() -> receiptService.validateReceiptCollectable(List.of(
                new ErpFinanceReceiptItemDO().setBizId(8L).setBizType(ErpBizTypeEnum.SALE_OUT.getType())
                        .setReceiptPrice(BigDecimal.ZERO))),
                FINANCE_RECEIPT_PRICE_MUST_POSITIVE);
    }

    @Test
    public void testValidateReceiptCollectable_settledBlocked() {
        when(saleOutService.getSaleOut(8L)).thenReturn(new ErpSaleOutDO().setId(8L).setOrderId(9L));
        when(saleOrderService.getUnpaidPrice(9L)).thenReturn(BigDecimal.ZERO);

        assertServiceException(() -> receiptService.validateReceiptCollectable(List.of(
                new ErpFinanceReceiptItemDO().setBizId(8L).setBizType(ErpBizTypeEnum.SALE_OUT.getType())
                        .setReceiptPrice(new BigDecimal("100")))),
                FINANCE_RECEIPT_BIZ_SETTLED);
    }

    @Test
    public void testApprove_blocksZeroReceipt() {
        when(financeReceiptMapper.selectById(1L)).thenReturn(new ErpFinanceReceiptDO()
                .setId(1L).setStatus(ErpAuditStatus.PROCESS.getStatus()));
        when(financeReceiptItemMapper.selectListByReceiptId(1L)).thenReturn(List.of(
                new ErpFinanceReceiptItemDO().setBizId(8L).setBizType(ErpBizTypeEnum.SALE_OUT.getType())
                        .setReceiptPrice(BigDecimal.ZERO)));

        assertServiceException(() -> receiptService.updateFinanceReceiptStatus(1L, ErpAuditStatus.APPROVE.getStatus()),
                FINANCE_RECEIPT_PRICE_MUST_POSITIVE);
        verify(financeReceiptMapper, never()).updateByIdAndStatus(any(), any(), any());
    }

}
