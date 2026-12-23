package cn.iocoder.yudao.module.erp.service.sale;

import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.milestone.ErpOrderMilestoneSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpOrderMilestoneDO;

import java.util.Collection;
import java.util.List;

/**
 * 直运销售订单跟单节点
 */
public interface ErpOrderMilestoneService {

    /**
     * 直运销售订单审核时插入 9 个节点；已存在则跳过。「下单」实际时间=审核时间。
     */
    void initForDropshipSale(Long saleOrderId);

    List<ErpOrderMilestoneDO> getMilestoneList(Long saleOrderId);

    List<ErpOrderMilestoneDO> getMilestoneList(Collection<Long> saleOrderIds);

    void updateMilestone(ErpOrderMilestoneSaveReqVO updateReqVO);

    void updateMilestoneBatch(List<ErpOrderMilestoneSaveReqVO> updateReqVOs);

    /**
     * 尾款收齐时点亮「收款」实际时间。
     */
    void tryCompleteReceipt(Long saleOrderId);

}
