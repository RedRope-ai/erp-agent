package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockPeriodCloseDO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.period.ErpStockPeriodClosePageReqVO;

import java.time.LocalDateTime;

/**
 * ERP 库存期间关账
 */
public interface ErpStockPeriodCloseService {

    /**
     * 关账。业务日期落在该月的单据此后不能新增、修改、反审。
     */
    Long closePeriod(String period);

    /**
     * 反关账。
     */
    void openPeriod(String period);

    PageResult<ErpStockPeriodCloseDO> getPeriodClosePage(ErpStockPeriodClosePageReqVO pageReqVO);

    /**
     * 业务日期所在月已关账则抛 {@code STOCK_PERIOD_CLOSED}。
     */
    void validateBizTimeOpen(LocalDateTime bizTime);

}
