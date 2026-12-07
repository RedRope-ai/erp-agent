package cn.iocoder.yudao.module.erp.service.stock.util;

import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderItemDO;

import java.math.BigDecimal;

/**
 * 订单行数量：关单后可执行上限 = count - closed_count。
 */
public final class ErpOrderQtyUtils {

    private ErpOrderQtyUtils() {
    }

    public static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    public static BigDecimal maxAllowOut(ErpSaleOrderItemDO item) {
        return nvl(item.getCount()).subtract(nvl(item.getClosedCount()));
    }

    public static BigDecimal remainOpenSale(ErpSaleOrderItemDO item) {
        return maxAllowOut(item).subtract(nvl(item.getOutCount()));
    }

    public static BigDecimal maxAllowIn(ErpPurchaseOrderItemDO item) {
        return nvl(item.getCount()).subtract(nvl(item.getClosedCount()));
    }

    public static BigDecimal remainOpenPurchase(ErpPurchaseOrderItemDO item) {
        return maxAllowIn(item).subtract(nvl(item.getInCount()));
    }

}
