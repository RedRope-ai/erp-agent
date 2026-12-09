package cn.iocoder.yudao.module.erp.controller.admin.stock;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.period.ErpStockPeriodClosePageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.period.ErpStockPeriodCloseRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.stock.ErpStockPeriodCloseDO;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockPeriodCloseService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;

@Tag(name = "管理后台 - ERP 期间关账")
@RestController
@RequestMapping("/erp/stock-period")
@Validated
public class ErpStockPeriodCloseController {

    @Resource
    private ErpStockPeriodCloseService periodCloseService;
    @Resource
    private AdminUserApi adminUserApi;

    @PutMapping("/close")
    @Operation(summary = "关账")
    @Parameter(name = "period", description = "期间 yyyy-MM", required = true, example = "2026-12")
    @PreAuthorize("@ss.hasPermission('erp:stock-period:close')")
    public CommonResult<Long> closePeriod(@RequestParam("period") @NotBlank String period) {
        return success(periodCloseService.closePeriod(period));
    }

    @PutMapping("/open")
    @Operation(summary = "反关账")
    @Parameter(name = "period", description = "期间 yyyy-MM", required = true, example = "2026-12")
    @PreAuthorize("@ss.hasPermission('erp:stock-period:open')")
    public CommonResult<Boolean> openPeriod(@RequestParam("period") @NotBlank String period) {
        periodCloseService.openPeriod(period);
        return success(true);
    }

    @GetMapping("/page")
    @Operation(summary = "获得关账分页")
    @PreAuthorize("@ss.hasPermission('erp:stock-period:query')")
    public CommonResult<PageResult<ErpStockPeriodCloseRespVO>> getPeriodClosePage(
            @Validated ErpStockPeriodClosePageReqVO pageReqVO) {
        PageResult<ErpStockPeriodCloseDO> pageResult = periodCloseService.getPeriodClosePage(pageReqVO);
        PageResult<ErpStockPeriodCloseRespVO> voPage = BeanUtils.toBean(pageResult, ErpStockPeriodCloseRespVO.class);
        Set<Long> userIds = convertSet(voPage.getList(), ErpStockPeriodCloseRespVO::getClosedBy);
        Map<Long, AdminUserRespDTO> userMap = adminUserApi.getUserMap(userIds);
        voPage.getList().forEach(item -> {
            if (item.getClosedBy() != null && userMap.get(item.getClosedBy()) != null) {
                item.setClosedByName(userMap.get(item.getClosedBy()).getNickname());
            }
        });
        return success(voPage);
    }

}
