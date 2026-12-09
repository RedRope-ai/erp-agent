package cn.iocoder.yudao.module.erp.service.stock;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.serial.ErpSerialNumberPageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpSerialNumberDO;
import cn.iocoder.yudao.module.erp.dal.mysql.product.ErpProductMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpSerialNumberMapper;
import cn.iocoder.yudao.module.erp.enums.stock.ErpSerialStatusEnum;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.erp.util.ErpNumberUtils.qty;

/**
 * ERP 序列号 Service 实现
 */
@Service
@Validated
public class ErpSerialNumberServiceImpl implements ErpSerialNumberService {

    @Resource
    private ErpSerialNumberMapper serialNumberMapper;
    @Resource
    private ErpProductMapper productMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void inbound(Long productId, Long warehouseId, String batchNo, String serialNos,
                        BigDecimal count, Integer bizType, Long bizId, Long bizItemId) {
        List<String> serialList = requireSerialsIfEnabled(productId, serialNos, count);
        if (CollUtil.isEmpty(serialList)) {
            return;
        }
        validateSerialCount(count, serialList);
        for (String serialNo : serialList) {
            if (serialNumberMapper.selectByProductIdAndSerialNo(productId, serialNo) != null) {
                throw exception(SERIAL_NUMBER_DUPLICATE, serialNo);
            }
            serialNumberMapper.insert(ErpSerialNumberDO.builder()
                    .serialNo(serialNo).productId(productId).warehouseId(warehouseId).batchNo(batchNo)
                    .status(ErpSerialStatusEnum.IN_STOCK.getStatus())
                    .bizType(bizType).bizId(bizId).bizItemId(bizItemId)
                    .build());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unInbound(Integer bizType, Long bizId) {
        List<ErpSerialNumberDO> serials = serialNumberMapper.selectListByBiz(bizType, bizId);
        for (ErpSerialNumberDO serial : serials) {
            if (!ErpSerialStatusEnum.IN_STOCK.getStatus().equals(serial.getStatus())) {
                throw exception(SERIAL_NUMBER_UNAPPROVE_FAIL, serial.getSerialNo());
            }
            serialNumberMapper.deleteById(serial.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void outbound(Long productId, Long warehouseId, String serialNos, BigDecimal count,
                         Integer bizType, Long bizId, Long bizItemId) {
        List<String> serialList = requireSerialsIfEnabled(productId, serialNos, count);
        if (CollUtil.isEmpty(serialList)) {
            return;
        }
        validateSerialCount(count, serialList);
        for (String serialNo : serialList) {
            ErpSerialNumberDO serial = serialNumberMapper.selectByProductIdAndSerialNo(productId, serialNo);
            if (serial == null || !ErpSerialStatusEnum.IN_STOCK.getStatus().equals(serial.getStatus())) {
                throw exception(SERIAL_NUMBER_NOT_IN_STOCK, serialNo);
            }
            if (warehouseId != null && serial.getWarehouseId() != null
                    && !warehouseId.equals(serial.getWarehouseId())) {
                throw exception(SERIAL_NUMBER_WAREHOUSE_NOT_MATCH, serialNo);
            }
            serialNumberMapper.updateById(new ErpSerialNumberDO().setId(serial.getId())
                    .setStatus(ErpSerialStatusEnum.SOLD.getStatus())
                    .setBizType(bizType).setBizId(bizId).setBizItemId(bizItemId));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unOutbound(Integer bizType, Long bizId) {
        List<ErpSerialNumberDO> serials = serialNumberMapper.selectListByBiz(bizType, bizId);
        for (ErpSerialNumberDO serial : serials) {
            if (!ErpSerialStatusEnum.SOLD.getStatus().equals(serial.getStatus())) {
                throw exception(SERIAL_NUMBER_UNAPPROVE_FAIL, serial.getSerialNo());
            }
            serialNumberMapper.updateById(new ErpSerialNumberDO().setId(serial.getId())
                    .setStatus(ErpSerialStatusEnum.IN_STOCK.getStatus()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saleReturn(Long productId, Long warehouseId, String serialNos, BigDecimal count,
                           Integer bizType, Long bizId, Long bizItemId) {
        List<String> serialList = requireSerialsIfEnabled(productId, serialNos, count);
        if (CollUtil.isEmpty(serialList)) {
            return;
        }
        validateSerialCount(count, serialList);
        for (String serialNo : serialList) {
            ErpSerialNumberDO serial = serialNumberMapper.selectByProductIdAndSerialNo(productId, serialNo);
            if (serial == null || !ErpSerialStatusEnum.SOLD.getStatus().equals(serial.getStatus())) {
                throw exception(SERIAL_NUMBER_NOT_SOLD, serialNo);
            }
            serialNumberMapper.updateById(new ErpSerialNumberDO().setId(serial.getId())
                    .setStatus(ErpSerialStatusEnum.IN_STOCK.getStatus())
                    .setWarehouseId(warehouseId)
                    .setBizType(bizType).setBizId(bizId).setBizItemId(bizItemId));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unSaleReturn(Integer bizType, Long bizId) {
        List<ErpSerialNumberDO> serials = serialNumberMapper.selectListByBiz(bizType, bizId);
        for (ErpSerialNumberDO serial : serials) {
            if (!ErpSerialStatusEnum.IN_STOCK.getStatus().equals(serial.getStatus())) {
                throw exception(SERIAL_NUMBER_UNAPPROVE_FAIL, serial.getSerialNo());
            }
            serialNumberMapper.updateById(new ErpSerialNumberDO().setId(serial.getId())
                    .setStatus(ErpSerialStatusEnum.SOLD.getStatus()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purchaseReturn(Long productId, Long warehouseId, String serialNos, BigDecimal count,
                               Integer bizType, Long bizId, Long bizItemId) {
        List<String> serialList = requireSerialsIfEnabled(productId, serialNos, count);
        if (CollUtil.isEmpty(serialList)) {
            return;
        }
        validateSerialCount(count, serialList);
        for (String serialNo : serialList) {
            ErpSerialNumberDO serial = serialNumberMapper.selectByProductIdAndSerialNo(productId, serialNo);
            if (serial == null || !ErpSerialStatusEnum.IN_STOCK.getStatus().equals(serial.getStatus())) {
                throw exception(SERIAL_NUMBER_NOT_IN_STOCK, serialNo);
            }
            if (warehouseId != null && serial.getWarehouseId() != null
                    && !warehouseId.equals(serial.getWarehouseId())) {
                throw exception(SERIAL_NUMBER_WAREHOUSE_NOT_MATCH, serialNo);
            }
            serialNumberMapper.updateById(new ErpSerialNumberDO().setId(serial.getId())
                    .setStatus(ErpSerialStatusEnum.RETURNED.getStatus())
                    .setBizType(bizType).setBizId(bizId).setBizItemId(bizItemId));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unPurchaseReturn(Integer bizType, Long bizId) {
        List<ErpSerialNumberDO> serials = serialNumberMapper.selectListByBiz(bizType, bizId);
        for (ErpSerialNumberDO serial : serials) {
            if (!ErpSerialStatusEnum.RETURNED.getStatus().equals(serial.getStatus())) {
                throw exception(SERIAL_NUMBER_UNAPPROVE_FAIL, serial.getSerialNo());
            }
            serialNumberMapper.updateById(new ErpSerialNumberDO().setId(serial.getId())
                    .setStatus(ErpSerialStatusEnum.IN_STOCK.getStatus()));
        }
    }

    @Override
    public List<ErpSerialNumberDO> getInStockList(Long productId, Long warehouseId) {
        return serialNumberMapper.selectListInStock(productId, warehouseId);
    }

    @Override
    public PageResult<ErpSerialNumberDO> getSerialNumberPage(ErpSerialNumberPageReqVO pageReqVO) {
        return serialNumberMapper.selectPage(pageReqVO);
    }

    private List<String> requireSerialsIfEnabled(Long productId, String serialNos, BigDecimal count) {
        List<String> serialList = parseSerialNos(serialNos);
        ErpProductDO product = productMapper.selectById(productId);
        boolean serialRequired = product != null && Boolean.TRUE.equals(product.getSerialEnabled());
        if (!serialRequired) {
            return serialList;
        }
        if (count == null || count.stripTrailingZeros().scale() > 0) {
            throw exception(SERIAL_NUMBER_COUNT_NOT_INTEGER, product.getName());
        }
        if (CollUtil.isEmpty(serialList)) {
            throw exception(SERIAL_NUMBER_REQUIRED, product.getName());
        }
        return serialList;
    }

    static List<String> parseSerialNos(String serialNos) {
        if (StrUtil.isBlank(serialNos)) {
            return Collections.emptyList();
        }
        return Arrays.stream(serialNos.replace('，', ',').replace('\n', ',').split(","))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
    }

    private static void validateSerialCount(BigDecimal count, List<String> serialList) {
        if (count == null || count.stripTrailingZeros().scale() > 0
                || count.intValue() != serialList.size()) {
            throw exception(SERIAL_NUMBER_COUNT_NOT_MATCH, serialList.size(), qty(count));
        }
    }

}
