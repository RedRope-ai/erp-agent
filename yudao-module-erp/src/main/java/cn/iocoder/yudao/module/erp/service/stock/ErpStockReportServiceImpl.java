package cn.iocoder.yudao.module.erp.service.stock;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.product.ErpProductRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockInOutReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockInOutRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.report.ErpStockWarningRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockRecordDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpWarehouseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.product.ErpProductMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockRecordMapper;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;

@Service
@Validated
public class ErpStockReportServiceImpl implements ErpStockReportService {

    @Resource
    private ErpProductMapper productMapper;
    @Resource
    private ErpStockMapper stockMapper;
    @Resource
    private ErpStockRecordMapper stockRecordMapper;
    @Resource
    private ErpProductService productService;
    @Resource
    private ErpWarehouseService warehouseService;

    @Override
    public List<ErpStockWarningRespVO> getWarningList() {
        List<ErpProductDO> products = productMapper.selectList(new LambdaQueryWrapper<ErpProductDO>()
                .gt(ErpProductDO::getMinStock, BigDecimal.ZERO)
                .orderByAsc(ErpProductDO::getId));
        if (CollUtil.isEmpty(products)) {
            return List.of();
        }
        Map<Long, ErpProductRespVO> productVoMap = productService.getProductVOMap(
                convertSet(products, ErpProductDO::getId));
        List<ErpStockWarningRespVO> result = new ArrayList<>();
        for (ErpProductDO product : products) {
            BigDecimal minStock = nvl(product.getMinStock());
            BigDecimal count = nvl(stockMapper.selectSumByProductId(product.getId()));
            if (count.compareTo(minStock) >= 0) {
                continue;
            }
            BigDecimal available = BigDecimal.ZERO;
            List<ErpStockDO> stocks = stockMapper.selectList(new LambdaQueryWrapper<ErpStockDO>()
                    .eq(ErpStockDO::getProductId, product.getId()));
            for (ErpStockDO stock : stocks) {
                available = available.add(stock.getAvailable());
            }
            ErpProductRespVO vo = productVoMap.get(product.getId());
            ErpStockWarningRespVO row = new ErpStockWarningRespVO();
            row.setProductId(product.getId());
            row.setProductName(vo != null ? vo.getName() : product.getName());
            row.setUnitName(vo != null ? vo.getUnitName() : null);
            row.setMinStock(minStock);
            row.setCount(count);
            row.setAvailable(available);
            row.setShortage(minStock.subtract(count));
            result.add(row);
        }
        return result;
    }

    @Override
    public List<ErpStockInOutRespVO> getInOutSummary(ErpStockInOutReqVO reqVO) {
        LocalDateTime start = reqVO.getStartTime();
        LocalDateTime end = reqVO.getEndTime();
        List<ErpStockDO> stocks = stockMapper.selectList(new LambdaQueryWrapper<ErpStockDO>()
                .eq(reqVO.getProductId() != null, ErpStockDO::getProductId, reqVO.getProductId())
                .eq(reqVO.getWarehouseId() != null, ErpStockDO::getWarehouseId, reqVO.getWarehouseId())
                .orderByAsc(ErpStockDO::getProductId)
                .orderByAsc(ErpStockDO::getWarehouseId));
        if (CollUtil.isEmpty(stocks)) {
            return List.of();
        }
        List<ErpStockRecordDO> records = stockRecordMapper.selectList(new LambdaQueryWrapper<ErpStockRecordDO>()
                .eq(reqVO.getProductId() != null, ErpStockRecordDO::getProductId, reqVO.getProductId())
                .eq(reqVO.getWarehouseId() != null, ErpStockRecordDO::getWarehouseId, reqVO.getWarehouseId())
                .ge(ErpStockRecordDO::getCreateTime, start));
        Map<String, List<ErpStockRecordDO>> recordMap = new HashMap<>();
        for (ErpStockRecordDO record : records) {
            recordMap.computeIfAbsent(stockKey(record), key -> new ArrayList<>()).add(record);
        }
        Map<Long, ErpProductRespVO> productMap = productService.getProductVOMap(
                convertSet(stocks, ErpStockDO::getProductId));
        Map<Long, ErpWarehouseDO> warehouseMap = warehouseService.getWarehouseMap(
                convertSet(stocks, ErpStockDO::getWarehouseId));
        List<ErpStockInOutRespVO> result = new ArrayList<>(stocks.size());
        for (ErpStockDO stock : stocks) {
            List<ErpStockRecordDO> stockRecords = recordMap.getOrDefault(
                    stockKey(stock.getProductId(), stock.getWarehouseId()), List.of());
            BigDecimal current = nvl(stock.getCount());
            BigDecimal afterStart = BigDecimal.ZERO;
            BigDecimal afterEnd = BigDecimal.ZERO;
            BigDecimal periodIn = BigDecimal.ZERO;
            BigDecimal periodOut = BigDecimal.ZERO;
            for (ErpStockRecordDO record : stockRecords) {
                BigDecimal delta = nvl(record.getCount());
                LocalDateTime time = record.getCreateTime();
                if (time == null) {
                    continue;
                }
                if (!time.isBefore(start)) {
                    afterStart = afterStart.add(delta);
                }
                if (!time.isBefore(end)) {
                    afterEnd = afterEnd.add(delta);
                }
                if (!time.isBefore(start) && time.isBefore(end)) {
                    if (delta.compareTo(BigDecimal.ZERO) > 0) {
                        periodIn = periodIn.add(delta);
                    } else if (delta.compareTo(BigDecimal.ZERO) < 0) {
                        periodOut = periodOut.add(delta.abs());
                    }
                }
            }
            ErpStockInOutRespVO row = new ErpStockInOutRespVO();
            row.setProductId(stock.getProductId());
            ErpProductRespVO product = productMap.get(stock.getProductId());
            row.setProductName(product != null ? product.getName() : null);
            row.setWarehouseId(stock.getWarehouseId());
            ErpWarehouseDO warehouse = warehouseMap.get(stock.getWarehouseId());
            row.setWarehouseName(warehouse != null ? warehouse.getName() : null);
            row.setOpeningCount(current.subtract(afterStart));
            row.setInCount(periodIn);
            row.setOutCount(periodOut);
            row.setClosingCount(current.subtract(afterEnd));
            result.add(row);
        }
        return result;
    }

    private String stockKey(ErpStockRecordDO record) {
        return stockKey(record.getProductId(), record.getWarehouseId());
    }

    private String stockKey(Long productId, Long warehouseId) {
        return productId + ":" + warehouseId;
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

}
