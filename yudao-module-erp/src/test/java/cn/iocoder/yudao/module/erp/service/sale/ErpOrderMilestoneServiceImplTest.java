package cn.iocoder.yudao.module.erp.service.sale;

import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.milestone.ErpOrderMilestoneSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpOrderMilestoneDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderDO;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpOrderMilestoneMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOrderMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.common.ErpBusinessModeEnum;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.DROPSHIP_SALE_NOT_DROPSHIP;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.SALE_ORDER_MILESTONE_NOT_APPROVE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 跟单节点：仅已审批直运单可维护。
 */
public class ErpOrderMilestoneServiceImplTest extends BaseMockitoUnitTest {

    @InjectMocks
    private ErpOrderMilestoneServiceImpl milestoneService;

    @Mock
    private ErpOrderMilestoneMapper milestoneMapper;
    @Mock
    private ErpSaleOrderMapper saleOrderMapper;

    @Test
    public void testUpdateMilestone_notApprove() {
        when(milestoneMapper.selectById(3L)).thenReturn(new ErpOrderMilestoneDO()
                .setId(3L).setSaleOrderId(1L));
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.PROCESS.getStatus())
                .setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode()));

        ErpOrderMilestoneSaveReqVO reqVO = new ErpOrderMilestoneSaveReqVO();
        reqVO.setId(3L);
        reqVO.setRemark("备货中");
        assertServiceException(() -> milestoneService.updateMilestone(reqVO), SALE_ORDER_MILESTONE_NOT_APPROVE);
        verify(milestoneMapper, never()).updateById(any(ErpOrderMilestoneDO.class));
    }

    @Test
    public void testUpdateMilestone_notDropship() {
        when(milestoneMapper.selectById(3L)).thenReturn(new ErpOrderMilestoneDO()
                .setId(3L).setSaleOrderId(1L));
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setBusinessMode(ErpBusinessModeEnum.NORMAL.getMode()));

        ErpOrderMilestoneSaveReqVO reqVO = new ErpOrderMilestoneSaveReqVO();
        reqVO.setId(3L);
        assertServiceException(() -> milestoneService.updateMilestone(reqVO), DROPSHIP_SALE_NOT_DROPSHIP);
        verify(milestoneMapper, never()).updateById(any(ErpOrderMilestoneDO.class));
    }

    @Test
    public void testUpdateMilestone_approvedDropship() {
        when(milestoneMapper.selectById(3L)).thenReturn(new ErpOrderMilestoneDO()
                .setId(3L).setSaleOrderId(1L));
        when(saleOrderMapper.selectById(1L)).thenReturn(new ErpSaleOrderDO().setId(1L)
                .setStatus(ErpAuditStatus.APPROVE.getStatus())
                .setBusinessMode(ErpBusinessModeEnum.DROPSHIP.getMode()));

        ErpOrderMilestoneSaveReqVO reqVO = new ErpOrderMilestoneSaveReqVO();
        reqVO.setId(3L);
        reqVO.setPlanTime(LocalDateTime.of(2026, 12, 20, 10, 0));
        reqVO.setActualTime(LocalDateTime.of(2026, 12, 19, 22, 0));
        reqVO.setRemark("已下单");
        milestoneService.updateMilestone(reqVO);

        verify(milestoneMapper).updateById(any(ErpOrderMilestoneDO.class));
    }

}
