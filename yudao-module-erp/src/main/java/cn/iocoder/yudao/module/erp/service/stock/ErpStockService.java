package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.stock.ErpStockPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockCostSnapshot;

import java.math.BigDecimal;

/**
 * ERP 产品库存 Service 接口
 *
 * @author 芋道源码
 */
public interface ErpStockService {

    /**
     * 获得产品库存
     *
     * @param id 编号
     * @return 库存
     */
    ErpStockDO getStock(Long id);

    /**
     * 基于产品 + 仓库，获得产品库存
     *
     * @param productId 产品编号
     * @param warehouseId 仓库编号
     * @return 产品库存
     */
    ErpStockDO getStock(Long productId, Long warehouseId);

    /**
     * 获得产品库存数量
     *
     * 如果不存在库存记录，则返回 0
     *
     * @param productId 产品编号
     * @return 产品库存数量
     */
    BigDecimal getStockCount(Long productId);

    /**
     * 获得产品库存分页
     *
     * @param pageReqVO 分页查询
     * @return 库存分页
     */
    PageResult<ErpStockDO> getStockPage(ErpStockPageReqVO pageReqVO);

    /**
     * 增量更新产品库存数量
     *
     * @param productId 产品编号
     * @param warehouseId 仓库编号
     * @param count 增量数量：正数，表示增加；负数，表示减少（按可用量校验）
     * @return 更新后的库存
     */
    BigDecimal updateStockCountIncrement(Long productId, Long warehouseId, BigDecimal count);

    /**
     * 按符号增减现存量并处理单位成本。
     * <p>
     * count &gt; 0 且 costPrice 非空：按 costPrice 移动加权入库；<br>
     * count &gt; 0 且 costPrice 为空：只加数量，不改 unit_cost；<br>
     * count &lt; 0 且 costPrice 非空：按原入库价倒回加权；<br>
     * count &lt; 0 且 costPrice 为空：出库，unit_cost 不变（剩余 0 则清零）。
     */
    ErpStockCostSnapshot applyCountChange(Long productId, Long warehouseId, BigDecimal count, BigDecimal costPrice);

    /**
     * 销售预占：增加 reserved_count，现存量不变。按可用量条件更新。
     */
    void reserve(Long productId, Long warehouseId, BigDecimal count);

    /**
     * 释放预占：减少 reserved_count。
     */
    void unreserve(Long productId, Long warehouseId, BigDecimal count);

    /**
     * 采购在途：增加 in_transit_count。
     */
    void addInTransit(Long productId, Long warehouseId, BigDecimal count);

    /**
     * 释放在途：减少 in_transit_count。
     */
    void removeInTransit(Long productId, Long warehouseId, BigDecimal count);

    /**
     * 销售出库：同时减少 reserved_count 与 count。出库不改变平均单价，剩余 0 则清零。
     *
     * @return 出库前单价与成本金额
     */
    ErpStockCostSnapshot shipFromReserved(Long productId, Long warehouseId, BigDecimal count);

    /**
     * 销售出库反审：恢复 count，加回 reserved_count。
     * originalOutboundCost 在库存已被出尽时用于重设 unit_cost。
     */
    ErpStockCostSnapshot unshipToReserved(Long productId, Long warehouseId, BigDecimal count,
                                          BigDecimal originalOutboundCost);

    /**
     * 采购入库：减少 in_transit_count，增加 count，并按 inboundUnitCost 移动加权。
     * inboundUnitCost 为空则只改数量。
     */
    ErpStockCostSnapshot receiveFromInTransit(Long productId, Long warehouseId, BigDecimal count,
                                              BigDecimal inboundUnitCost);

    /**
     * 采购入库反审：回滚在途与现存量，并按原入库价倒回加权。
     * originalInboundCost 为空则只改数量（剩余 0 仍清零 unit_cost）。
     */
    ErpStockCostSnapshot unreceiveToInTransit(Long productId, Long warehouseId, BigDecimal count,
                                              BigDecimal originalInboundCost);

}
