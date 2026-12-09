package cn.iocoder.yudao.module.erp.service.stock.util;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderItemDO;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 订单行数量：关单后可执行上限 = count - closed_count。
 */
public final class ErpOrderQtyUtils {

    private ErpOrderQtyUtils() {
    }

    public static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /**
     * 已审核退货合计不得超过已审核出库/入库合计。
     */
    public static void assertNotExceed(Map<Long, BigDecimal> actual, Map<Long, BigDecimal> limit,
                                      Function<Long, String> nameFn, ErrorCode errorCode) {
        if (actual == null || actual.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, BigDecimal> entry : actual.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            BigDecimal used = nvl(entry.getValue());
            BigDecimal max = nvl(limit == null ? null : limit.get(entry.getKey()));
            if (used.compareTo(max) > 0) {
                throw exception(errorCode, nameFn.apply(entry.getKey()), max);
            }
        }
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
