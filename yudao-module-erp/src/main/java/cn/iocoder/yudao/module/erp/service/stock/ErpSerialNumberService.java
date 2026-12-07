package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.serial.ErpSerialNumberPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpSerialNumberDO;

import java.math.BigDecimal;
import java.util.List;

/**
 * ERP 序列号 Service
 *
 * 绑定时机写死为销售出库审核：IN_STOCK → SOLD。订单预占仍按数量。
 */
public interface ErpSerialNumberService {

    /**
     * 采购入库审核：创建 IN_STOCK。serialNos 为空则跳过。
     */
    void inbound(Long productId, Long warehouseId, String batchNo, String serialNos,
                 BigDecimal count, Integer bizType, Long bizId, Long bizItemId);

    /**
     * 采购入库反审：删除本单创建且仍为 IN_STOCK 的序列号。
     */
    void unInbound(Integer bizType, Long bizId);

    /**
     * 销售出库审核：IN_STOCK → SOLD。
     */
    void outbound(Long productId, Long warehouseId, String serialNos, BigDecimal count,
                  Integer bizType, Long bizId, Long bizItemId);

    /**
     * 销售出库反审：SOLD → IN_STOCK。
     */
    void unOutbound(Integer bizType, Long bizId);

    /**
     * 退货：SOLD → RETURNED。退货菜单停用时仍提供给单测。
     */
    void markReturned(Long productId, String serialNo, Integer bizType, Long bizId, Long bizItemId);

    List<ErpSerialNumberDO> getInStockList(Long productId, Long warehouseId);

    PageResult<ErpSerialNumberDO> getSerialNumberPage(ErpSerialNumberPageReqVO pageReqVO);

}
