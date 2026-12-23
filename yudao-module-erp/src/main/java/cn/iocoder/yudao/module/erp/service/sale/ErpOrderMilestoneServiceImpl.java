package cn.iocoder.yudao.module.erp.service.sale;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.milestone.ErpOrderMilestoneSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpOrderMilestoneDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderDO;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpOrderMilestoneMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.common.ErpBusinessModeEnum;
import cn.iocoder.yudao.module.erp.enums.sale.ErpOrderMilestoneNodeEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.DROPSHIP_SALE_NOT_DROPSHIP;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.MILESTONE_NOT_EXISTS;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_MILESTONE_NOT_APPROVE;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_NOT_EXISTS;

@Service
@Validated
public class ErpOrderMilestoneServiceImpl implements ErpOrderMilestoneService {

    @Resource
    private ErpOrderMilestoneMapper milestoneMapper;
    @Resource
    private ErpSaleOrderMapper saleOrderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void initForDropshipSale(Long saleOrderId) {
        List<ErpOrderMilestoneDO> exist = milestoneMapper.selectListBySaleOrderId(saleOrderId);
        if (CollUtil.isNotEmpty(exist)) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<ErpOrderMilestoneDO> rows = new ArrayList<>();
        for (ErpOrderMilestoneNodeEnum node : ErpOrderMilestoneNodeEnum.values()) {
            ErpOrderMilestoneDO row = new ErpOrderMilestoneDO();
            row.setSaleOrderId(saleOrderId);
            row.setNodeCode(node.getCode());
            row.setSort(node.getCode());
            if (node == ErpOrderMilestoneNodeEnum.ORDER) {
                row.setActualTime(now);
            }
            rows.add(row);
        }
        milestoneMapper.insertBatch(rows);
    }

    @Override
    public List<ErpOrderMilestoneDO> getMilestoneList(Long saleOrderId) {
        return milestoneMapper.selectListBySaleOrderId(saleOrderId);
    }

    @Override
    public List<ErpOrderMilestoneDO> getMilestoneList(Collection<Long> saleOrderIds) {
        if (CollUtil.isEmpty(saleOrderIds)) {
            return Collections.emptyList();
        }
        return milestoneMapper.selectListBySaleOrderIds(saleOrderIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMilestone(ErpOrderMilestoneSaveReqVO updateReqVO) {
        ErpOrderMilestoneDO exist = milestoneMapper.selectById(updateReqVO.getId());
        if (exist == null) {
            throw exception(MILESTONE_NOT_EXISTS);
        }
        validateDropshipApproved(exist.getSaleOrderId());
        milestoneMapper.updateById(new ErpOrderMilestoneDO()
                .setId(updateReqVO.getId())
                .setPlanTime(updateReqVO.getPlanTime())
                .setActualTime(updateReqVO.getActualTime())
                .setRemark(updateReqVO.getRemark()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMilestoneBatch(List<ErpOrderMilestoneSaveReqVO> updateReqVOs) {
        if (CollUtil.isEmpty(updateReqVOs)) {
            return;
        }
        updateReqVOs.forEach(this::updateMilestone);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void tryCompleteReceipt(Long saleOrderId) {
        ErpOrderMilestoneDO receipt = milestoneMapper.selectBySaleOrderIdAndNode(
                saleOrderId, ErpOrderMilestoneNodeEnum.RECEIPT.getCode());
        if (receipt == null || receipt.getActualTime() != null) {
            return;
        }
        milestoneMapper.updateById(new ErpOrderMilestoneDO().setId(receipt.getId())
                .setActualTime(LocalDateTime.now()));
    }

    private void validateDropshipApproved(Long saleOrderId) {
        ErpSaleOrderDO saleOrder = saleOrderMapper.selectById(saleOrderId);
        if (saleOrder == null) {
            throw exception(SALE_ORDER_NOT_EXISTS);
        }
        if (!ErpBusinessModeEnum.isDropship(saleOrder.getBusinessMode())) {
            throw exception(DROPSHIP_SALE_NOT_DROPSHIP);
        }
        if (!ErpAuditStatus.APPROVE.getStatus().equals(saleOrder.getStatus())) {
            throw exception(SALE_ORDER_MILESTONE_NOT_APPROVE);
        }
    }

}
