package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.record.ErpStockRecordPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockRecordDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockRecordMapper;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockCostSnapshot;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockRecordCreateReqBO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/**
 * ERP 产品库存明细 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ErpStockRecordServiceImpl implements ErpStockRecordService {

    @Resource
    private ErpStockRecordMapper stockRecordMapper;

    @Resource
    private ErpStockService stockService;

    @Override
    public ErpStockRecordDO getStockRecord(Long id) {
        return stockRecordMapper.selectById(id);
    }

    @Override
    public PageResult<ErpStockRecordDO> getStockRecordPage(ErpStockRecordPageReqVO pageReqVO) {
        return stockRecordMapper.selectPage(pageReqVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErpStockCostSnapshot createStockRecord(ErpStockRecordCreateReqBO createReqBO) {
        ErpStockCostSnapshot snapshot = stockService.applyCountChange(
                createReqBO.getProductId(), createReqBO.getWarehouseId(),
                createReqBO.getCount(), createReqBO.getCostPrice());
        if (createReqBO.getCostPrice() == null) {
            createReqBO.setCostPrice(snapshot.getCostPrice());
        }
        if (createReqBO.getCostAmount() == null) {
            createReqBO.setCostAmount(snapshot.getCostAmount());
        }
        insertStockRecord(createReqBO);
        return snapshot;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createStockRecordAfterStockUpdated(ErpStockRecordCreateReqBO createReqBO) {
        insertStockRecord(createReqBO);
    }

    private void insertStockRecord(ErpStockRecordCreateReqBO createReqBO) {
        ErpStockDO stock = stockService.getStock(createReqBO.getProductId(), createReqBO.getWarehouseId());
        BigDecimal totalCount = stock != null && stock.getCount() != null ? stock.getCount() : BigDecimal.ZERO;
        ErpStockRecordDO stockRecord = BeanUtils.toBean(createReqBO, ErpStockRecordDO.class)
                .setTotalCount(totalCount);
        stockRecordMapper.insert(stockRecord);
    }

}