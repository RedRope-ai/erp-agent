package cn.iocoder.yudao.module.erp.service.stock;

/**
 * 单据号软删撞唯一索引处理：历史已删行改成 {@code 原单号#id}，正在删的单据号保持不变。
 */
public interface ErpBizNoDuplicateService {

    String PURCHASE_ORDER = "erp_purchase_order";
    String PURCHASE_IN = "erp_purchase_in";
    String PURCHASE_RETURN = "erp_purchase_return";
    String SALE_ORDER = "erp_sale_order";
    String SALE_OUT = "erp_sale_out";
    String SALE_RETURN = "erp_sale_return";
    String STOCK_IN = "erp_stock_in";
    String STOCK_OUT = "erp_stock_out";
    String STOCK_MOVE = "erp_stock_move";
    String STOCK_CHECK = "erp_stock_check";
    String FINANCE_PAYMENT = "erp_finance_payment";
    String FINANCE_RECEIPT = "erp_finance_receipt";

    /**
     * 释放已逻辑删除且单号相同的历史行，避免当前行再删时撞 {@code (tenant_id, no, deleted)}。
     *
     * @param table  白名单内的单据表名
     * @param no     正在删除的单据号
     * @param keepId 正在删除的主键，不会改这条
     */
    void releaseDeletedNo(String table, String no, Long keepId);

}
