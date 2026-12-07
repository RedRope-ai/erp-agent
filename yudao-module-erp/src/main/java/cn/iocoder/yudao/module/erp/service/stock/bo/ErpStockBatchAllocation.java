package cn.iocoder.yudao.module.erp.service.stock.bo;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 批次增减明细，写入出入库项 batch_allocations，反审按此回滚。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErpStockBatchAllocation {

    private String batchNo;
    private BigDecimal count;

    public static String toJson(List<ErpStockBatchAllocation> allocations) {
        if (CollUtil.isEmpty(allocations)) {
            return null;
        }
        return JSONUtil.toJsonStr(allocations);
    }

    public static List<ErpStockBatchAllocation> parse(String json) {
        if (StrUtil.isBlank(json)) {
            return Collections.emptyList();
        }
        return JSONUtil.toList(json, ErpStockBatchAllocation.class);
    }

    public static String joinBatchNos(List<ErpStockBatchAllocation> allocations) {
        if (CollUtil.isEmpty(allocations)) {
            return null;
        }
        return allocations.stream().map(ErpStockBatchAllocation::getBatchNo)
                .filter(StrUtil::isNotBlank).collect(Collectors.joining(","));
    }

}
