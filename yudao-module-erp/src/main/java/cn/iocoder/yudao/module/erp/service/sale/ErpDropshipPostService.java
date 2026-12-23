package cn.iocoder.yudao.module.erp.service.sale;

/**
 * 直发过账：同一事务内生成并审核采购入库 + 销售出库，仓库=直发仓，净结存 0。
 */
public interface ErpDropshipPostService {

    void post(Long saleOrderId);

    void unpost(Long saleOrderId);

}
