package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockInOutReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockInOutRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockWarningRespVO;

import java.util.List;

public interface ErpStockReportService {

    List<ErpStockWarningRespVO> getWarningList();

    List<ErpStockInOutRespVO> getInOutSummary(ErpStockInOutReqVO reqVO);

}
