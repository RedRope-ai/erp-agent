package cn.iocoder.yudao.module.erp.service.stock;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.period.ErpStockPeriodClosePageReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockPeriodCloseDO;
import cn.iocoder.yudao.module.erp.dal.mysql.stock.ErpStockPeriodCloseMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_ALREADY_CLOSED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_CLOSED;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_INVALID;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.STOCK_PERIOD_NOT_CLOSED;

@Service
@Validated
public class ErpStockPeriodCloseServiceImpl implements ErpStockPeriodCloseService {

    private static final DateTimeFormatter PERIOD_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Resource
    private ErpStockPeriodCloseMapper periodCloseMapper;

    @Override
    public Long closePeriod(String period) {
        String normalized = normalize(period);
        ErpStockPeriodCloseDO exists = periodCloseMapper.selectByPeriod(normalized);
        if (exists != null && Boolean.TRUE.equals(exists.getClosed())) {
            throw exception(STOCK_PERIOD_ALREADY_CLOSED, normalized);
        }
        LocalDateTime now = LocalDateTime.now();
        Long userId = getLoginUserId();
        if (exists == null) {
            ErpStockPeriodCloseDO row = new ErpStockPeriodCloseDO()
                    .setPeriod(normalized)
                    .setClosed(true)
                    .setClosedTime(now)
                    .setClosedBy(userId);
            periodCloseMapper.insert(row);
            return row.getId();
        }
        exists.setClosed(true).setClosedTime(now).setClosedBy(userId);
        periodCloseMapper.updateById(exists);
        return exists.getId();
    }

    @Override
    public void openPeriod(String period) {
        String normalized = normalize(period);
        ErpStockPeriodCloseDO exists = periodCloseMapper.selectByPeriod(normalized);
        if (exists == null || !Boolean.TRUE.equals(exists.getClosed())) {
            throw exception(STOCK_PERIOD_NOT_CLOSED, normalized);
        }
        exists.setClosed(false);
        periodCloseMapper.updateById(exists);
    }

    @Override
    public PageResult<ErpStockPeriodCloseDO> getPeriodClosePage(ErpStockPeriodClosePageReqVO pageReqVO) {
        return periodCloseMapper.selectPage(pageReqVO);
    }

    @Override
    public void validateBizTimeOpen(LocalDateTime bizTime) {
        if (bizTime == null) {
            return;
        }
        String period = bizTime.format(PERIOD_FORMAT);
        ErpStockPeriodCloseDO row = periodCloseMapper.selectByPeriod(period);
        if (row != null && Boolean.TRUE.equals(row.getClosed())) {
            throw exception(STOCK_PERIOD_CLOSED, period);
        }
    }

    private static String normalize(String period) {
        if (period == null) {
            throw exception(STOCK_PERIOD_INVALID);
        }
        try {
            return YearMonth.parse(period, PERIOD_FORMAT).format(PERIOD_FORMAT);
        } catch (DateTimeParseException ex) {
            throw exception(STOCK_PERIOD_INVALID);
        }
    }

}
