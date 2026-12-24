package cn.iocoder.yudao.module.erp.controller.admin.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.excel.core.util.ExcelUtils;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierImportExcelVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierProductItemVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierProductRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.supplier.ErpSupplierSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.common.vo.ErpImportRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import cn.iocoder.yudao.module.erp.service.purchase.ErpSupplierService;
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
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.apilog.core.enums.OperateTypeEnum.EXPORT;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;

@Tag(name = "管理后台 - ERP 供应商")
@RestController
@RequestMapping("/erp/supplier")
@Validated
public class ErpSupplierController {

    @Resource
    private ErpSupplierService supplierService;

    @PostMapping("/create")
    @Operation(summary = "创建供应商")
    @PreAuthorize("@ss.hasPermission('erp:supplier:create')")
    public CommonResult<Long> createSupplier(@Valid @RequestBody ErpSupplierSaveReqVO createReqVO) {
        return success(supplierService.createSupplier(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "更新供应商")
    @PreAuthorize("@ss.hasPermission('erp:supplier:update')")
    public CommonResult<Boolean> updateSupplier(@Valid @RequestBody ErpSupplierSaveReqVO updateReqVO) {
        supplierService.updateSupplier(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除供应商")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('erp:supplier:delete')")
    public CommonResult<Boolean> deleteSupplier(@RequestParam("id") Long id) {
        supplierService.deleteSupplier(id);
        return success(true);
    }

    @GetMapping("/next-sort")
    @Operation(summary = "获得下一个排序值")
    @PreAuthorize("@ss.hasPermission('erp:supplier:query')")
    public CommonResult<Integer> getSupplierNextSort() {
        return success(supplierService.getNextSort());
    }

    @GetMapping("/get")
    @Operation(summary = "获得供应商")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('erp:supplier:query')")
    public CommonResult<ErpSupplierRespVO> getSupplier(@RequestParam("id") Long id) {
        ErpSupplierDO supplier = supplierService.getSupplier(id);
        ErpSupplierRespVO vo = BeanUtils.toBean(supplier, ErpSupplierRespVO.class);
        if (vo != null) {
            vo.setProducts(BeanUtils.toBean(supplierService.getSupplierProductList(id), ErpSupplierProductItemVO.class));
        }
        return success(vo);
    }

    @GetMapping("/page")
    @Operation(summary = "获得供应商分页")
    @PreAuthorize("@ss.hasPermission('erp:supplier:query')")
    public CommonResult<PageResult<ErpSupplierRespVO>> getSupplierPage(@Valid ErpSupplierPageReqVO pageReqVO) {
        PageResult<ErpSupplierDO> pageResult = supplierService.getSupplierPage(pageReqVO);
        PageResult<ErpSupplierRespVO> voPage = BeanUtils.toBean(pageResult, ErpSupplierRespVO.class);
        if (CollUtil.isNotEmpty(voPage.getList())) {
            Map<Long, Integer> countMap = supplierService.getSupplierProductCountMap(
                    convertSet(voPage.getList(), ErpSupplierRespVO::getId));
            voPage.getList().forEach(vo -> vo.setProductCount(countMap.getOrDefault(vo.getId(), 0)));
        }
        return success(voPage);
    }

    @GetMapping("/product-list")
    @Operation(summary = "获得供应商的供货产品清单")
    @Parameter(name = "supplierId", description = "供应商编号", required = true, example = "2004")
    @PreAuthorize("@ss.hasPermission('erp:supplier:query')")
    public CommonResult<List<ErpSupplierProductRespVO>> getSupplierProductList(
            @RequestParam("supplierId") Long supplierId) {
        supplierService.validateSupplierExists(supplierId);
        return success(supplierService.getSupplierProductDetailList(supplierId));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获得供应商精简列表", description = "只包含被开启的供应商；传 productId 时只返回供应该产品的供应商，未维护关系则返回空")
    @Parameter(name = "productId", description = "产品编号，传了则按供货关系过滤")
    public CommonResult<List<ErpSupplierRespVO>> getSupplierSimpleList(
            @RequestParam(value = "productId", required = false) Long productId) {
        List<ErpSupplierDO> list = productId != null
                ? supplierService.getEnabledSuppliersByProductId(productId)
                : supplierService.getSupplierListByStatus(CommonStatusEnum.ENABLE.getStatus());
        return success(convertList(list, supplier -> new ErpSupplierRespVO()
                .setId(supplier.getId()).setName(supplier.getName())
                .setSupplierType(supplier.getSupplierType())
                .setContact(supplier.getContact()).setMobile(supplier.getMobile())));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "导出供应商 Excel")
    @PreAuthorize("@ss.hasPermission('erp:supplier:export')")
    @ApiAccessLog(operateType = EXPORT)
    public void exportSupplierExcel(@Valid ErpSupplierPageReqVO pageReqVO,
              HttpServletResponse response) throws IOException {
        pageReqVO.setPageSize(PageParam.PAGE_SIZE_NONE);
        List<ErpSupplierDO> list = supplierService.getSupplierPage(pageReqVO).getList();
        // 导出 Excel
        ExcelUtils.write(response, "供应商.xls", "数据", ErpSupplierRespVO.class,
                        BeanUtils.toBean(list, ErpSupplierRespVO.class));
    }

    @GetMapping("/get-import-template")
    @Operation(summary = "获得供应商导入模板")
    public void importTemplate(HttpServletResponse response) throws IOException {
        // 手动创建导入 demo
        List<ErpSupplierImportExcelVO> list = Arrays.asList(
                ErpSupplierImportExcelVO.builder().name("示例供应商").contact("张三").mobile("15601691300")
                        .status(CommonStatusEnum.ENABLE.getStatus()).sort(1).build(),
                ErpSupplierImportExcelVO.builder().name("示例供应商2").contact("李四").telephone("021-12345678")
                        .status(CommonStatusEnum.ENABLE.getStatus()).sort(2).build()
        );
        // 输出
        ExcelUtils.write(response, "供应商导入模板.xls", "数据", ErpSupplierImportExcelVO.class, list);
    }

    @PostMapping("/import")
    @Operation(summary = "导入供应商")
    @Parameters({
            @Parameter(name = "file", description = "Excel 文件", required = true),
            @Parameter(name = "updateSupport", description = "是否支持更新，默认为 false", example = "true")
    })
    @PreAuthorize("@ss.hasPermission('erp:supplier:create')")
    public CommonResult<ErpImportRespVO> importExcel(@RequestParam("file") MultipartFile file,
                                                     @RequestParam(value = "updateSupport", required = false,
                                                             defaultValue = "false") Boolean updateSupport) throws Exception {
        List<ErpSupplierImportExcelVO> list = ExcelUtils.read(file, ErpSupplierImportExcelVO.class);
        return success(supplierService.importSupplierList(list, updateSupport));
    }

}