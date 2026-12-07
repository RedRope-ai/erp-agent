package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.batch.ErpStockBatchPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockBatchDO;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockBatchAllocation;

import java.math.BigDecimal;
import java.util.List;

/**
 * ERP 库存批次 Service
 */
public interface ErpStockBatchService {

    /**
     * 入库增加批次现存量。batchNo 为空则跳过（无批次产品）。
     */
    List<ErpStockBatchAllocation> increaseOnInbound(Long productId, Long warehouseId,
                                                    BigDecimal count, String batchNo);

    /**
     * 出库扣减。指定 batchNo 则扣该批；为空则 FIFO。仓库无任何批次且未指定批次号则跳过。
     */
    List<ErpStockBatchAllocation> decreaseOnOutbound(Long productId, Long warehouseId,
                                                     BigDecimal count, String batchNo);

    /**
     * 按明细回滚：入库反审减少，出库反审增加。
     */
    void rollback(Long productId, Long warehouseId, List<ErpStockBatchAllocation> allocations, boolean inbound);

    List<ErpStockBatchDO> getInStockList(Long productId, Long warehouseId);

    PageResult<ErpStockBatchDO> getStockBatchPage(ErpStockBatchPageReqVO pageReqVO);

}
