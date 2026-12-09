package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFinancePaymentDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.ErpFinanceReceiptDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseReturnDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleReturnDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockCheckDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockMoveDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockOutDO;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFinancePaymentMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.ErpFinanceReceiptMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseOrderMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleReturnMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockCheckMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockInMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockMoveMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockOutMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * 关账前扫描期间内未审核单据。
 */
@Component
public class ErpUnapprovedBillScanner {

    @Resource
    private ErpSaleOrderMapper saleOrderMapper;
    @Resource
    private ErpSaleOutMapper saleOutMapper;
    @Resource
    private ErpSaleReturnMapper saleReturnMapper;
    @Resource
    private ErpPurchaseOrderMapper purchaseOrderMapper;
    @Resource
    private ErpPurchaseInMapper purchaseInMapper;
    @Resource
    private ErpPurchaseReturnMapper purchaseReturnMapper;
    @Resource
    private ErpStockInMapper stockInMapper;
    @Resource
    private ErpStockOutMapper stockOutMapper;
    @Resource
    private ErpStockMoveMapper stockMoveMapper;
    @Resource
    private ErpStockCheckMapper stockCheckMapper;
    @Resource
    private ErpFinanceReceiptMapper financeReceiptMapper;
    @Resource
    private ErpFinancePaymentMapper financePaymentMapper;

    public List<String> listLabels(LocalDateTime start, LocalDateTime end) {
        List<String> labels = new ArrayList<>();
        labels.addAll(scan("销售订单", saleOrderMapper, ErpSaleOrderDO::getStatus,
                ErpSaleOrderDO::getOrderTime, ErpSaleOrderDO::getNo, start, end));
        labels.addAll(scan("销售出库", saleOutMapper, ErpSaleOutDO::getStatus,
                ErpSaleOutDO::getOutTime, ErpSaleOutDO::getNo, start, end));
        labels.addAll(scan("销售退货", saleReturnMapper, ErpSaleReturnDO::getStatus,
                ErpSaleReturnDO::getReturnTime, ErpSaleReturnDO::getNo, start, end));
        labels.addAll(scan("采购订单", purchaseOrderMapper, ErpPurchaseOrderDO::getStatus,
                ErpPurchaseOrderDO::getOrderTime, ErpPurchaseOrderDO::getNo, start, end));
        labels.addAll(scan("采购入库", purchaseInMapper, ErpPurchaseInDO::getStatus,
                ErpPurchaseInDO::getInTime, ErpPurchaseInDO::getNo, start, end));
        labels.addAll(scan("采购退货", purchaseReturnMapper, ErpPurchaseReturnDO::getStatus,
                ErpPurchaseReturnDO::getReturnTime, ErpPurchaseReturnDO::getNo, start, end));
        labels.addAll(scan("其它入库", stockInMapper, ErpStockInDO::getStatus,
                ErpStockInDO::getInTime, ErpStockInDO::getNo, start, end));
        labels.addAll(scan("其它出库", stockOutMapper, ErpStockOutDO::getStatus,
                ErpStockOutDO::getOutTime, ErpStockOutDO::getNo, start, end));
        labels.addAll(scan("库存调拨", stockMoveMapper, ErpStockMoveDO::getStatus,
                ErpStockMoveDO::getMoveTime, ErpStockMoveDO::getNo, start, end));
        labels.addAll(scan("库存盘点", stockCheckMapper, ErpStockCheckDO::getStatus,
                ErpStockCheckDO::getCheckTime, ErpStockCheckDO::getNo, start, end));
        labels.addAll(scan("收款单", financeReceiptMapper, ErpFinanceReceiptDO::getStatus,
                ErpFinanceReceiptDO::getReceiptTime, ErpFinanceReceiptDO::getNo, start, end));
        labels.addAll(scan("付款单", financePaymentMapper, ErpFinancePaymentDO::getStatus,
                ErpFinancePaymentDO::getPaymentTime, ErpFinancePaymentDO::getNo, start, end));
        return labels;
    }

    private <T> List<String> scan(String type, BaseMapper<T> mapper, SFunction<T, Integer> statusGetter,
                                 SFunction<T, LocalDateTime> timeGetter, Function<T, String> noGetter,
                                 LocalDateTime start, LocalDateTime end) {
        List<T> rows = mapper.selectList(new LambdaQueryWrapper<T>()
                .eq(statusGetter, ErpAuditStatus.PROCESS.getStatus())
                .ge(timeGetter, start)
                .lt(timeGetter, end)
                .last("LIMIT 50"));
        List<String> labels = new ArrayList<>(rows.size());
        for (T row : rows) {
            labels.add(type + noGetter.apply(row));
        }
        return labels;
    }

}
