package cn.iocoder.yudao.module.erp.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ErpNumberUtils {

    /** 数量转文案：去掉多余的 0 */
    public static String qty(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    /** 金额转文案：固定两位小数 */
    public static String amount(BigDecimal value) {
        return value == null ? "" : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
