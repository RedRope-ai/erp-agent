package cn.iocoder.yudao.module.erp.controller.admin.sale;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.collection.MapUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.product.ErpProductRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.milestone.ErpOrderMilestoneRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.milestone.ErpOrderMilestoneSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.order.ErpSaleOrderPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.order.ErpSaleOrderRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.order.ErpSaleOrderSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.common.vo.ErpImportRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.order.ErpSaleOrderItemImportExcelVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpCustomerDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpOrderMilestoneDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutDO;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.service.common.ErpProductItemImportService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.sale.ErpCustomerService;
import cn.iocoder.yudao.module.erp.service.sale.ErpDropshipPostService;
import cn.iocoder.yudao.module.erp.service.sale.ErpOrderMilestoneService;
import cn.iocoder.yudao.module.erp.service.sale.ErpSaleOrderService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.EXPORT;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMultiMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;

@Tag(name = "管理后台 - ERP 销售订单")
@RestController
@RequestMapping("/erp/sale-order")
@Validated
public class ErpSaleOrderController {

    @Resource
    private ErpSaleOrderService saleOrderService;
    @Resource
    private ErpStockService stockService;
    @Resource
    private ErpProductService productService;
    @Resource
    private ErpCustomerService customerService;

    @Resource
    private AdminUserApi adminUserApi;

    @Resource
    private ErpProductItemImportService itemImportService;
    @Resource
    private ErpDropshipPostService dropshipPostService;
    @Resource
    private ErpOrderMilestoneService milestoneService;
    @Resource
    private ErpSaleOutMapper saleOutMapper;

    @PostMapping("/create")
    @Operation(summary = "创建销售订单")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:create')")
    public CommonResult<Long> createSaleOrder(@Valid @RequestBody ErpSaleOrderSaveReqVO createReqVO) {
        return success(saleOrderService.createSaleOrder(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新销售订单")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update')")
    public CommonResult<Boolean> updateSaleOrder(@Valid @RequestBody ErpSaleOrderSaveReqVO updateReqVO) {
        saleOrderService.updateSaleOrder(updateReqVO);
        return success(true);
    }

    @PutMapping("/update-status")
    @Operation(summary = "更新销售订单的状态")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update-status')")
    public CommonResult<Boolean> updateSaleOrderStatus(@RequestParam("id") Long id,
                                                      @RequestParam("status") Integer status) {
        saleOrderService.updateSaleOrderStatus(id, status);
        return success(true);
    }

    @PostMapping("/create-purchase-orders")
    @Operation(summary = "直运销售订单生成工厂直发采购订单")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update')")
    public CommonResult<List<Long>> createPurchaseOrders(@RequestParam("id") Long id) {
        return success(saleOrderService.createPurchaseOrders(id));
    }

    @PostMapping("/dropship-post")
    @Operation(summary = "直发过账")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update-status')")
    public CommonResult<Boolean> dropshipPost(@RequestParam("id") Long id) {
        dropshipPostService.post(id);
        return success(true);
    }

    @PostMapping("/dropship-unpost")
    @Operation(summary = "撤销直发过账")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update-status')")
    public CommonResult<Boolean> dropshipUnpost(@RequestParam("id") Long id) {
        dropshipPostService.unpost(id);
        return success(true);
    }

    @GetMapping("/milestone/list")
    @Operation(summary = "获得跟单节点列表")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:query')")
    public CommonResult<List<ErpOrderMilestoneRespVO>> getMilestoneList(@RequestParam("saleOrderId") Long saleOrderId) {
        return success(BeanUtils.toBean(milestoneService.getMilestoneList(saleOrderId), ErpOrderMilestoneRespVO.class,
                this::fillMilestoneOverdue));
    }

    @PutMapping("/milestone/update")
    @Operation(summary = "更新跟单节点")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update')")
    public CommonResult<Boolean> updateMilestone(@Valid @RequestBody ErpOrderMilestoneSaveReqVO updateReqVO) {
        milestoneService.updateMilestone(updateReqVO);
        return success(true);
    }

    @PutMapping("/milestone/batch-update")
    @Operation(summary = "批量更新跟单节点")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update')")
    public CommonResult<Boolean> updateMilestoneBatch(@Valid @RequestBody ErpOrderMilestoneSaveReqVO.Batch batch) {
        milestoneService.updateMilestoneBatch(batch.getItems());
        return success(true);
    }

    @PutMapping("/close")
    @Operation(summary = "关单，关闭剩余数量并释放预占")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update-status')")
    public CommonResult<Boolean> closeSaleOrder(@RequestParam("id") Long id) {
        saleOrderService.closeSaleOrder(id);
        return success(true);
    }

    @PutMapping("/close-item")
    @Operation(summary = "关闭指定订单行剩余数量")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:update-status')")
    public CommonResult<Boolean> closeSaleOrderItem(@RequestParam("id") Long id,
                                                    @RequestParam("itemId") Long itemId) {
        saleOrderService.closeSaleOrderItem(id, itemId);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除销售订单")
    @Parameter(name = "ids", description = "编号数组", required = true)
    @PreAuthorize("@ss.hasPermission('erp:sale-order:delete')")
    public CommonResult<Boolean> deleteSaleOrder(@RequestParam("ids") List<Long> ids) {
        saleOrderService.deleteSaleOrder(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获得销售订单")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:query')")
    public CommonResult<ErpSaleOrderRespVO> getSaleOrder(@RequestParam("id") Long id) {
        ErpSaleOrderDO saleOrder = saleOrderService.getSaleOrder(id);
        if (saleOrder == null) {
            return success(null);
        }
        List<ErpSaleOrderItemDO> saleOrderItemList = saleOrderService.getSaleOrderItemListByOrderId(id);
        Map<Long, ErpProductRespVO> productMap = productService.getProductVOMap(
                convertSet(saleOrderItemList, ErpSaleOrderItemDO::getProductId));
        return success(BeanUtils.toBean(saleOrder, ErpSaleOrderRespVO.class, saleOrderVO -> {
            fillSaleOrderFinance(saleOrderVO);
            fillSaleOrderMilestone(saleOrderVO, milestoneService.getMilestoneList(id));
            saleOrderVO.setItems(BeanUtils.toBean(saleOrderItemList, ErpSaleOrderRespVO.Item.class, item -> {
                    BigDecimal stockCount = stockService.getStockCount(item.getProductId());
                    item.setStockCount(stockCount != null ? stockCount : BigDecimal.ZERO);
                    MapUtils.findAndThen(productMap, item.getProductId(), product -> item.setProductName(product.getName())
                            .setProductBarCode(product.getBarCode()).setProductUnitName(product.getUnitName())
                            .setBatchEnabled(product.getBatchEnabled()).setSerialEnabled(product.getSerialEnabled()));
                }));
        }));
    }

    @GetMapping("/page")
    @Operation(summary = "获得销售订单分页")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:query')")
    public CommonResult<PageResult<ErpSaleOrderRespVO>> getSaleOrderPage(@Valid ErpSaleOrderPageReqVO pageReqVO) {
        PageResult<ErpSaleOrderDO> pageResult = saleOrderService.getSaleOrderPage(pageReqVO);
        return success(buildSaleOrderVOPageResult(pageResult));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出销售订单 Excel")
    @PreAuthorize("@ss.hasPermission('erp:sale-order:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportSaleOrderExcel(@Valid ErpSaleOrderPageReqVO pageReqVO,
                                    HttpServletResponse response) throws IOException {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<ErpSaleOrderRespVO> list = buildSaleOrderVOPageResult(saleOrderService.getSaleOrderPage(pageReqVO)).getList();
        // 导出 Excel
        ExcelUtils.write(response, "销售订单.xls", "数据", ErpSaleOrderRespVO.class, list);
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得销售订单明细导入模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        // 手动创建导出 demo
        List<ErpSaleOrderItemImportExcelVO> list = Collections.singletonList(
                ErpSaleOrderItemImportExcelVO.builder()
                        .productBarCode("示例产品条码").productPrice(new BigDecimal("10.00"))
                        .count(new BigDecimal("100")).taxPercent(new BigDecimal("13"))
                        .remark("示例备注").build()
        );
        // 输出
        ExcelUtils.write(response, "销售订单明细导入模板.xls", "数据", ErpSaleOrderItemImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入销售订单明细")
    @Parameters({
            @Parameter(name = "file", description = "Excel 文件", required = true),
            @Parameter(name = "updateSupport", description = "是否支持更新，默认为 false", example = "true")
    })
    @PreAuthorize("@ss.hasPermission('erp:sale-order:create')")
    public CommonResult<ErpImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                      @RequestParam(value = "updateSupport", required = false,
                                                              defaultValue = "false") Boolean updateSupport) throws Exception {
        List<ErpSaleOrderItemImportExcelVO> list = ExcelUtils.read(file, ErpSaleOrderItemImportExcelVO.class);
        return success(itemImportService.importItems(list));
    }

    private PageResult<ErpSaleOrderRespVO> buildSaleOrderVOPageResult(PageResult<ErpSaleOrderDO> pageResult) {
        if (CollUtil.isEmpty(pageResult.getList())) {
            return PageResult.empty(pageResult.getTotal());
        }
        // 1.1 订单项
        List<ErpSaleOrderItemDO> saleOrderItemList = saleOrderService.getSaleOrderItemListByOrderIds(
                convertSet(pageResult.getList(), ErpSaleOrderDO::getId));
        Map<Long, List<ErpSaleOrderItemDO>> saleOrderItemMap = convertMultiMap(saleOrderItemList, ErpSaleOrderItemDO::getOrderId);
        // 1.2 产品信息
        Map<Long, ErpProductRespVO> productMap = productService.getProductVOMap(
                convertSet(saleOrderItemList, ErpSaleOrderItemDO::getProductId));
        // 1.3 客户信息
        Map<Long, ErpCustomerDO> customerMap = customerService.getCustomerMap(
                convertSet(pageResult.getList(), ErpSaleOrderDO::getCustomerId));
        // 1.4 管理员信息
        Map<Long, AdminUserRespDTO> userMap = adminUserApi.getUserMap(
                convertSet(pageResult.getList(), saleOrder -> Long.parseLong(saleOrder.getCreator())));
        Map<Long, List<ErpOrderMilestoneDO>> milestoneMap = convertMultiMap(
                milestoneService.getMilestoneList(convertSet(pageResult.getList(), ErpSaleOrderDO::getId)),
                ErpOrderMilestoneDO::getSaleOrderId);
        // 2. 开始拼接
        return BeanUtils.toBean(pageResult, ErpSaleOrderRespVO.class, saleOrder -> {
            saleOrder.setItems(BeanUtils.toBean(saleOrderItemMap.get(saleOrder.getId()), ErpSaleOrderRespVO.Item.class,
                    item -> MapUtils.findAndThen(productMap, item.getProductId(), product -> item.setProductName(product.getName())
                            .setProductBarCode(product.getBarCode()).setProductUnitName(product.getUnitName())
                            .setBatchEnabled(product.getBatchEnabled()).setSerialEnabled(product.getSerialEnabled()))));
            saleOrder.setProductNames(CollUtil.join(saleOrder.getItems(), "，", ErpSaleOrderRespVO.Item::getProductName));
            MapUtils.findAndThen(customerMap, saleOrder.getCustomerId(), supplier -> saleOrder.setCustomerName(supplier.getName()));
            MapUtils.findAndThen(userMap, Long.parseLong(saleOrder.getCreator()), user -> saleOrder.setCreatorName(user.getNickname()));
            fillSaleOrderFinance(saleOrder);
            fillSaleOrderMilestone(saleOrder, milestoneMap.get(saleOrder.getId()));
        });
    }

    private void fillSaleOrderFinance(ErpSaleOrderRespVO saleOrder) {
        BigDecimal orderReceipt = saleOrder.getReceiptPrice() != null ? saleOrder.getReceiptPrice() : BigDecimal.ZERO;
        BigDecimal outReceipt = BigDecimal.ZERO;
        List<ErpSaleOutDO> outs = saleOutMapper.selectListByOrderId(saleOrder.getId());
        if (CollUtil.isNotEmpty(outs)) {
            for (ErpSaleOutDO out : outs) {
                if (out.getReceiptPrice() != null) {
                    outReceipt = outReceipt.add(out.getReceiptPrice());
                }
            }
        }
        saleOrder.setOutReceiptPrice(outReceipt);
        saleOrder.setTotalReceiptPrice(orderReceipt.add(outReceipt));
        BigDecimal total = saleOrder.getTotalPrice() != null ? saleOrder.getTotalPrice() : BigDecimal.ZERO;
        saleOrder.setUnpaidPrice(total.subtract(saleOrder.getTotalReceiptPrice()));
        boolean overdue = false;
        LocalDate today = LocalDate.now();
        if (saleOrder.getUnpaidPrice().compareTo(BigDecimal.ZERO) > 0) {
            LocalDateTime due = saleOrder.getBalanceDueDate() != null
                    ? saleOrder.getBalanceDueDate() : saleOrder.getDepositDueDate();
            overdue = due != null && due.toLocalDate().isBefore(today);
        }
        saleOrder.setOverdue(overdue);
    }

    private void fillSaleOrderMilestone(ErpSaleOrderRespVO saleOrder, List<ErpOrderMilestoneDO> milestones) {
        if (CollUtil.isEmpty(milestones)) {
            return;
        }
        LocalDate today = LocalDate.now();
        ErpOrderMilestoneDO current = milestones.stream()
                .filter(m -> m.getActualTime() == null)
                .findFirst()
                .orElse(null);
        if (current == null) {
            return;
        }
        saleOrder.setCurrentNodeCode(current.getNodeCode());
        saleOrder.setCurrentNodeOverdue(current.getPlanTime() != null
                && current.getPlanTime().toLocalDate().isBefore(today));
    }

    private void fillMilestoneOverdue(ErpOrderMilestoneRespVO vo) {
        vo.setOverdue(vo.getActualTime() == null && vo.getPlanTime() != null
                && vo.getPlanTime().toLocalDate().isBefore(LocalDate.now()));
    }

}
