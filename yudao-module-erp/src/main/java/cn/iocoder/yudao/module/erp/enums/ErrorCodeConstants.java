package cn.iocoder.yudao.module.erp.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * ERP 错误码枚举类
 * <p>
 * erp 系统，使用 1-030-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== ERP 供应商（1-030-100-000） ==========
    ErrorCode SUPPLIER_NOT_EXISTS = new ErrorCode(1_030_100_000, "供应商不存在");
    ErrorCode SUPPLIER_NOT_ENABLE = new ErrorCode(1_030_100_000, "供应商({})未启用");

    // ========== ERP 采购订单（1-030-101-000） ==========
    ErrorCode PURCHASE_ORDER_NOT_EXISTS = new ErrorCode(1_030_101_000, "采购订单不存在");
    ErrorCode PURCHASE_ORDER_DELETE_FAIL_APPROVE = new ErrorCode(1_030_101_001, "采购订单({})已审核，无法删除");
    ErrorCode PURCHASE_ORDER_PROCESS_FAIL = new ErrorCode(1_030_101_002, "反审核失败，只有已审核的采购订单才能反审核");
    ErrorCode PURCHASE_ORDER_APPROVE_FAIL = new ErrorCode(1_030_101_003, "审核失败，只有未审核的采购订单才能审核");
    ErrorCode PURCHASE_ORDER_NO_EXISTS = new ErrorCode(1_030_101_004, "生成采购单号失败，请重新提交");
    ErrorCode PURCHASE_ORDER_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_101_005, "采购订单({})已审核，无法修改");
    ErrorCode PURCHASE_ORDER_NOT_APPROVE = new ErrorCode(1_030_101_006, "采购订单未审核，无法操作");
    ErrorCode PURCHASE_ORDER_ITEM_IN_FAIL_PRODUCT_EXCEED = new ErrorCode(1_030_101_007, "采购订单项({})超过最大允许入库数量({})");
    ErrorCode PURCHASE_ORDER_PROCESS_FAIL_EXISTS_IN = new ErrorCode(1_030_101_008, "反审核失败，已存在对应的采购入库单");
ErrorCode PURCHASE_ORDER_ITEM_RETURN_FAIL_IN_EXCEED = new ErrorCode(1_030_101_009, "采购订单项({})超过最大允许退货数量({})");
    ErrorCode PURCHASE_ORDER_PROCESS_FAIL_EXISTS_RETURN = new ErrorCode(1_030_101_010, "反审核失败，已存在对应的采购退货单");
    ErrorCode PURCHASE_ORDER_ITEM_WAREHOUSE_REQUIRED = new ErrorCode(1_030_101_011, "采购订单项仓库不能为空");
    ErrorCode PURCHASE_ORDER_CLOSE_FAIL_NO_REMAIN = new ErrorCode(1_030_101_012, "关单失败，没有可关闭的剩余数量");
    ErrorCode PURCHASE_ORDER_PROCESS_FAIL_EXISTS_CLOSE = new ErrorCode(1_030_101_013, "反审核失败，订单已关单");
    ErrorCode PURCHASE_ORDER_CLOSE_FAIL_EXISTS_UNAPPROVED_IN = new ErrorCode(1_030_101_014, "关单失败，存在未审核的采购入库单{}，请先审核或作废");
    ErrorCode PURCHASE_ORDER_PRODUCT_NOT_IN_SUPPLIER = new ErrorCode(1_030_101_015, "产品【{}】不在该供应商的供货范围内");

    // ========== ERP 采购入库（1-030-102-000） ==========
    ErrorCode PURCHASE_IN_NOT_EXISTS = new ErrorCode(1_030_102_000, "采购入库单不存在");
    ErrorCode PURCHASE_IN_DELETE_FAIL_APPROVE = new ErrorCode(1_030_102_001, "采购入库单({})已审核，无法删除");
    ErrorCode PURCHASE_IN_PROCESS_FAIL = new ErrorCode(1_030_102_002, "反审核失败，只有已审核的入库单才能反审核");
    ErrorCode PURCHASE_IN_APPROVE_FAIL = new ErrorCode(1_030_102_003, "审核失败，只有未审核的入库单才能审核");
    ErrorCode PURCHASE_IN_NO_EXISTS = new ErrorCode(1_030_102_004, "生成入库单失败，请重新提交");
    ErrorCode PURCHASE_IN_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_102_005, "采购入库单({})已审核，无法修改");
    ErrorCode PURCHASE_IN_NOT_APPROVE = new ErrorCode(1_030_102_006, "采购入库单未审核，无法操作");
    ErrorCode PURCHASE_IN_FAIL_PAYMENT_PRICE_EXCEED = new ErrorCode(1_030_102_007, "付款金额({})超过采购入库单总金额({})");
    ErrorCode PURCHASE_IN_PROCESS_FAIL_EXISTS_PAYMENT = new ErrorCode(1_030_102_008, "反审核失败，已存在对应的付款单");
    ErrorCode PURCHASE_IN_ITEM_WAREHOUSE_NOT_MATCH = new ErrorCode(1_030_102_009, "采购入库仓库必须与采购订单项仓库一致，禁止改仓");
    ErrorCode PURCHASE_IN_PROCESS_FAIL_REASON_REQUIRED = new ErrorCode(1_030_102_010, "反审核失败，必须填写原因");
    ErrorCode PURCHASE_IN_PROCESS_FAIL_ALREADY_SOLD = new ErrorCode(1_030_102_011, "该批货物已全部出库，需先做销售退货再反审入库");
    ErrorCode PURCHASE_IN_ALLOCATE_FAIL_ZERO_COUNT = new ErrorCode(1_030_102_012, "整单数量为 0，无法分摊其它费用");
    ErrorCode PURCHASE_IN_PROCESS_FAIL_EXISTS_RETURN = new ErrorCode(1_030_102_013, "反审核失败，产品【{}】已有已审核退货，剩余已审核入库不足({})");

    // ========== ERP 采购退货（1-030-103-000） ==========
    ErrorCode PURCHASE_RETURN_NOT_EXISTS = new ErrorCode(1_030_103_000, "采购退货单不存在");
    ErrorCode PURCHASE_RETURN_DELETE_FAIL_APPROVE = new ErrorCode(1_030_103_001, "采购退货单({})已审核，无法删除");
    ErrorCode PURCHASE_RETURN_PROCESS_FAIL = new ErrorCode(1_030_103_002, "反审核失败，只有已审核的退货单才能反审核");
    ErrorCode PURCHASE_RETURN_APPROVE_FAIL = new ErrorCode(1_030_103_003, "审核失败，只有未审核的退货单才能审核");
    ErrorCode PURCHASE_RETURN_NO_EXISTS = new ErrorCode(1_030_103_004, "生成退货单失败，请重新提交");
    ErrorCode PURCHASE_RETURN_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_103_005, "采购退货单({})已审核，无法修改");
    ErrorCode PURCHASE_RETURN_NOT_APPROVE = new ErrorCode(1_030_103_006, "采购退货单未审核，无法操作");
    ErrorCode PURCHASE_RETURN_FAIL_REFUND_PRICE_EXCEED = new ErrorCode(1_030_103_007, "退款金额({})超过采购退货单总金额({})");
    ErrorCode PURCHASE_RETURN_PROCESS_FAIL_EXISTS_REFUND = new ErrorCode(1_030_103_008, "反审核失败，已存在对应的退款单");

    // ========== ERP 客户（1-030-200-000）==========
    ErrorCode CUSTOMER_NOT_EXISTS = new ErrorCode(1_020_200_000, "客户不存在");
    ErrorCode CUSTOMER_NOT_ENABLE = new ErrorCode(1_020_200_001, "客户({})未启用");

    // ========== ERP 销售订单（1-030-201-000） ==========
    ErrorCode SALE_ORDER_NOT_EXISTS = new ErrorCode(1_020_201_000, "销售订单不存在");
    ErrorCode SALE_ORDER_DELETE_FAIL_APPROVE = new ErrorCode(1_020_201_001, "销售订单({})已审核，无法删除");
    ErrorCode SALE_ORDER_PROCESS_FAIL = new ErrorCode(1_020_201_002, "反审核失败，只有已审核的销售订单才能反审核");
    ErrorCode SALE_ORDER_APPROVE_FAIL = new ErrorCode(1_020_201_003, "审核失败，只有未审核的销售订单才能审核");
    ErrorCode SALE_ORDER_NO_EXISTS = new ErrorCode(1_020_201_004, "生成销售单号失败，请重新提交");
    ErrorCode SALE_ORDER_UPDATE_FAIL_APPROVE = new ErrorCode(1_020_201_005, "销售订单({})已审核，无法修改");
    ErrorCode SALE_ORDER_NOT_APPROVE = new ErrorCode(1_020_201_006, "销售订单未审核，无法操作");
    ErrorCode SALE_ORDER_ITEM_OUT_FAIL_PRODUCT_EXCEED = new ErrorCode(1_020_201_007, "销售订单项({})超过最大允许出库数量({})");
    ErrorCode SALE_ORDER_PROCESS_FAIL_EXISTS_OUT = new ErrorCode(1_020_201_008, "反审核失败，已存在对应的销售出库单");
    ErrorCode SALE_ORDER_ITEM_RETURN_FAIL_OUT_EXCEED = new ErrorCode(1_020_201_009, "销售订单项({})超过最大允许退货数量({})");
    ErrorCode SALE_ORDER_PROCESS_FAIL_EXISTS_RETURN = new ErrorCode(1_020_201_010, "反审核失败，已存在对应的销售退货单");
    ErrorCode SALE_ORDER_ITEM_WAREHOUSE_REQUIRED = new ErrorCode(1_020_201_011, "销售订单项仓库不能为空");
    ErrorCode SALE_ORDER_CLOSE_FAIL_NO_REMAIN = new ErrorCode(1_020_201_012, "关单失败，没有可关闭的剩余数量");
    ErrorCode SALE_ORDER_PROCESS_FAIL_EXISTS_CLOSE = new ErrorCode(1_020_201_013, "反审核失败，订单已关单");
    ErrorCode SALE_ORDER_CLOSE_FAIL_EXISTS_UNAPPROVED_OUT = new ErrorCode(1_020_201_014, "关单失败，存在未审核的销售出库单{}，请先审核或作废");
    ErrorCode SALE_ORDER_ACCOUNT_REQUIRED = new ErrorCode(1_020_201_015, "结算账户必填");

    // ========== ERP 销售出库（1-030-202-000） ==========
    ErrorCode SALE_OUT_NOT_EXISTS = new ErrorCode(1_020_202_000, "销售出库单不存在");
    ErrorCode SALE_OUT_DELETE_FAIL_APPROVE = new ErrorCode(1_020_202_001, "销售出库单({})已审核，无法删除");
    ErrorCode SALE_OUT_PROCESS_FAIL = new ErrorCode(1_020_202_002, "反审核失败，只有已审核的出库单才能反审核");
    ErrorCode SALE_OUT_APPROVE_FAIL = new ErrorCode(1_020_202_003, "审核失败，只有未审核的出库单才能审核");
    ErrorCode SALE_OUT_NO_EXISTS = new ErrorCode(1_020_202_004, "生成出库单失败，请重新提交");
    ErrorCode SALE_OUT_UPDATE_FAIL_APPROVE = new ErrorCode(1_020_202_005, "销售出库单({})已审核，无法修改");
    ErrorCode SALE_OUT_NOT_APPROVE = new ErrorCode(1_020_202_006, "销售出库单未审核，无法操作");
    ErrorCode SALE_OUT_FAIL_RECEIPT_PRICE_EXCEED = new ErrorCode(1_020_202_007, "收款金额({})超过销售出库单总金额({})");
    ErrorCode SALE_OUT_PROCESS_FAIL_EXISTS_RECEIPT = new ErrorCode(1_020_202_008, "反审核失败，已存在对应的收款单");
    ErrorCode SALE_OUT_ITEM_WAREHOUSE_NOT_MATCH = new ErrorCode(1_020_202_009, "销售出库仓库必须与销售订单项仓库一致，禁止改仓");
    ErrorCode SALE_OUT_PROCESS_FAIL_REASON_REQUIRED = new ErrorCode(1_020_202_010, "反审核失败，必须填写原因");
    ErrorCode SALE_OUT_PROCESS_FAIL_EXISTS_RETURN = new ErrorCode(1_020_202_011, "反审核失败，产品【{}】已有已审核退货，剩余已审核出库不足({})");

    // ========== ERP 销售退货（1-030-203-000） ==========
    ErrorCode SALE_RETURN_NOT_EXISTS = new ErrorCode(1_020_203_000, "销售退货单不存在");
    ErrorCode SALE_RETURN_DELETE_FAIL_APPROVE = new ErrorCode(1_020_203_001, "销售退货单({})已审核，无法删除");
    ErrorCode SALE_RETURN_PROCESS_FAIL = new ErrorCode(1_020_203_002, "反审核失败，只有已审核的退货单才能反审核");
    ErrorCode SALE_RETURN_APPROVE_FAIL = new ErrorCode(1_020_203_003, "审核失败，只有未审核的退货单才能审核");
    ErrorCode SALE_RETURN_NO_EXISTS = new ErrorCode(1_020_203_004, "生成退货单失败，请重新提交");
    ErrorCode SALE_RETURN_UPDATE_FAIL_APPROVE = new ErrorCode(1_020_203_005, "销售退货单({})已审核，无法修改");
    ErrorCode SALE_RETURN_NOT_APPROVE = new ErrorCode(1_020_203_006, "销售退货单未审核，无法操作");
    ErrorCode SALE_RETURN_FAIL_REFUND_PRICE_EXCEED = new ErrorCode(1_020_203_007, "退款金额({})超过销售退货单总金额({})");
    ErrorCode SALE_RETURN_PROCESS_FAIL_EXISTS_REFUND = new ErrorCode(1_020_203_008, "反审核失败，已存在对应的退款单");
    ErrorCode SALE_RETURN_COST_NOT_FOUND = new ErrorCode(1_020_203_009, "找不到对应出库成本，无法审核退货。请补全出库成本，不要用现价兜底");

    // ========== ERP 仓库 1-030-400-000 ==========
    ErrorCode WAREHOUSE_NOT_EXISTS = new ErrorCode(1_030_400_000, "仓库不存在");
    ErrorCode WAREHOUSE_NOT_ENABLE = new ErrorCode(1_030_400_001, "仓库({})未启用");
    ErrorCode WAREHOUSE_DROPSHIP_EXISTS = new ErrorCode(1_030_400_002, "租户下已存在直发仓，不能再新增");
    ErrorCode WAREHOUSE_DROPSHIP_CANNOT_DEFAULT = new ErrorCode(1_030_400_003, "直发仓不能设为默认仓库");

    // ========== ERP 其它入库单 1-030-401-000 ==========
    ErrorCode STOCK_IN_NOT_EXISTS = new ErrorCode(1_030_401_000, "其它入库单不存在");
    ErrorCode STOCK_IN_DELETE_FAIL_APPROVE = new ErrorCode(1_030_401_001, "其它入库单({})已审核，无法删除");
    ErrorCode STOCK_IN_PROCESS_FAIL = new ErrorCode(1_030_401_002, "反审核失败，只有已审核的入库单才能反审核");
    ErrorCode STOCK_IN_APPROVE_FAIL = new ErrorCode(1_030_401_003, "审核失败，只有未审核的入库单才能审核");
    ErrorCode STOCK_IN_NO_EXISTS = new ErrorCode(1_030_401_004, "生成入库单失败，请重新提交");
    ErrorCode STOCK_IN_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_401_005, "其它入库单({})已审核，无法修改");

    // ========== ERP 其它出库单 1-030-402-000 ==========
    ErrorCode STOCK_OUT_NOT_EXISTS = new ErrorCode(1_030_402_000, "其它出库单不存在");
    ErrorCode STOCK_OUT_DELETE_FAIL_APPROVE = new ErrorCode(1_030_402_001, "其它出库单({})已审核，无法删除");
    ErrorCode STOCK_OUT_PROCESS_FAIL = new ErrorCode(1_030_402_002, "反审核失败，只有已审核的出库单才能反审核");
    ErrorCode STOCK_OUT_APPROVE_FAIL = new ErrorCode(1_030_402_003, "审核失败，只有未审核的出库单才能审核");
    ErrorCode STOCK_OUT_NO_EXISTS = new ErrorCode(1_030_402_004, "生成出库单失败，请重新提交");
    ErrorCode STOCK_OUT_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_402_005, "其它出库单({})已审核，无法修改");

    // ========== ERP 库存调拨单 1-030-403-000 ==========
    ErrorCode STOCK_MOVE_NOT_EXISTS = new ErrorCode(1_030_402_000, "库存调拨单不存在");
    ErrorCode STOCK_MOVE_DELETE_FAIL_APPROVE = new ErrorCode(1_030_402_001, "库存调拨单({})已审核，无法删除");
    ErrorCode STOCK_MOVE_PROCESS_FAIL = new ErrorCode(1_030_402_002, "反审核失败，只有已审核的调拨单才能反审核");
    ErrorCode STOCK_MOVE_APPROVE_FAIL = new ErrorCode(1_030_402_003, "审核失败，只有未审核的调拨单才能审核");
    ErrorCode STOCK_MOVE_NO_EXISTS = new ErrorCode(1_030_402_004, "生成调拨号失败，请重新提交");
    ErrorCode STOCK_MOVE_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_402_005, "库存调拨单({})已审核，无法修改");

    // ========== ERP 库存盘点单 1-030-403-000 ==========
    ErrorCode STOCK_CHECK_NOT_EXISTS = new ErrorCode(1_030_403_000, "库存盘点单不存在");
    ErrorCode STOCK_CHECK_DELETE_FAIL_APPROVE = new ErrorCode(1_030_403_001, "库存盘点单({})已审核，无法删除");
    ErrorCode STOCK_CHECK_PROCESS_FAIL = new ErrorCode(1_030_403_002, "反审核失败，只有已审核的盘点单才能反审核");
    ErrorCode STOCK_CHECK_APPROVE_FAIL = new ErrorCode(1_030_403_003, "审核失败，只有未审核的盘点单才能审核");
    ErrorCode STOCK_CHECK_NO_EXISTS = new ErrorCode(1_030_403_004, "生成盘点号失败，请重新提交");
    ErrorCode STOCK_CHECK_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_403_005, "库存盘点单({})已审核，无法修改");

    // ========== ERP 产品库存 1-030-404-000 ==========
    ErrorCode STOCK_COUNT_NEGATIVE = new ErrorCode(1_030_404_000, "操作失败，产品({})所在仓库({})的库存：{}，小于变更数量：{}");
    ErrorCode STOCK_COUNT_NEGATIVE2 = new ErrorCode(1_030_404_001, "操作失败，产品({})所在仓库({})的库存不足");
    ErrorCode STOCK_RESERVED_NOT_ENOUGH = new ErrorCode(1_030_404_002, "操作失败，产品({})所在仓库({})的预占不足");
    ErrorCode STOCK_IN_TRANSIT_NOT_ENOUGH = new ErrorCode(1_030_404_003, "操作失败，产品({})所在仓库({})的在途不足");
    ErrorCode STOCK_BATCH_NOT_ENOUGH = new ErrorCode(1_030_404_004, "操作失败，产品({})所在仓库({})的批次库存不足");
    ErrorCode SERIAL_NUMBER_DUPLICATE = new ErrorCode(1_030_404_005, "序列号({})已存在");
    ErrorCode SERIAL_NUMBER_NOT_IN_STOCK = new ErrorCode(1_030_404_006, "序列号({})不在库，无法出库");
    ErrorCode SERIAL_NUMBER_NOT_SOLD = new ErrorCode(1_030_404_007, "序列号({})未售出，无法退货");
    ErrorCode SERIAL_NUMBER_COUNT_NOT_MATCH = new ErrorCode(1_030_404_008, "序列号个数({})必须等于数量({})");
    ErrorCode SERIAL_NUMBER_UNAPPROVE_FAIL = new ErrorCode(1_030_404_009, "序列号({})状态不允许反审");
    ErrorCode SERIAL_NUMBER_WAREHOUSE_NOT_MATCH = new ErrorCode(1_030_404_010, "序列号({})仓库与出库仓库不一致");
    ErrorCode BATCH_NO_REQUIRED = new ErrorCode(1_030_404_011, "产品【{}】启用了批次管理，请填写批次号");
    ErrorCode SERIAL_NUMBER_REQUIRED = new ErrorCode(1_030_404_012, "产品【{}】启用了序列号管理，请填写序列号");
    ErrorCode SERIAL_NUMBER_COUNT_NOT_INTEGER = new ErrorCode(1_030_404_013, "产品【{}】启用了序列号管理，数量必须为整数");
    ErrorCode STOCK_PERIOD_CLOSED = new ErrorCode(1_030_404_020, "期间 {} 已关账，不能新增、修改或反审单据");
    ErrorCode STOCK_PERIOD_ALREADY_CLOSED = new ErrorCode(1_030_404_021, "期间 {} 已经关账");
    ErrorCode STOCK_PERIOD_NOT_CLOSED = new ErrorCode(1_030_404_022, "期间 {} 尚未关账");
    ErrorCode STOCK_PERIOD_INVALID = new ErrorCode(1_030_404_023, "期间格式错误，应为 yyyy-MM");
    ErrorCode STOCK_PERIOD_HAS_UNAPPROVED = new ErrorCode(1_030_404_024, "关账失败，期间内还有 {} 张未审核单据，例如：{}");
    ErrorCode STOCK_COUNT_CONCURRENT = new ErrorCode(1_030_404_025, "库存成本正在被其他单据修改，请重试");

    // ========== ERP 产品 1-030-500-000 ==========
    ErrorCode PRODUCT_NOT_EXISTS = new ErrorCode(1_030_500_000, "产品不存在");
    ErrorCode PRODUCT_NOT_ENABLE = new ErrorCode(1_030_500_001, "产品({})未启用");
    ErrorCode PRODUCT_DELETE_FAIL_PURCHASE_ORDER_EXISTS = new ErrorCode(1_030_500_002, "产品已被采购订单引用，无法删除");
    ErrorCode PRODUCT_DELETE_FAIL_PURCHASE_IN_EXISTS = new ErrorCode(1_030_500_003, "产品已被采购入库单引用，无法删除");
    ErrorCode PRODUCT_DELETE_FAIL_PURCHASE_RETURN_EXISTS = new ErrorCode(1_030_500_004, "产品已被采购退货单引用，无法删除");
    ErrorCode PRODUCT_DELETE_FAIL_SALE_ORDER_EXISTS = new ErrorCode(1_030_500_005, "产品已被销售订单引用，无法删除");
    ErrorCode PRODUCT_DELETE_FAIL_SALE_OUT_EXISTS = new ErrorCode(1_030_500_006, "产品已被销售出库单引用，无法删除");
    ErrorCode PRODUCT_DELETE_FAIL_SALE_RETURN_EXISTS = new ErrorCode(1_030_500_007, "产品已被销售退货单引用，无法删除");
    ErrorCode PRODUCT_DELETE_FAIL_STOCK_IN_EXISTS = new ErrorCode(1_030_500_008, "产品已被其它入库单引用，无法删除");
    ErrorCode PRODUCT_DELETE_FAIL_STOCK_OUT_EXISTS = new ErrorCode(1_030_500_009, "产品已被其它出库单引用，无法删除");
    ErrorCode PRODUCT_DELETE_FAIL_STOCK_CHECK_EXISTS = new ErrorCode(1_030_500_010, "产品已被盘点单引用，无法删除");

    // ========== ERP 产品分类 1-030-501-000 ==========
    ErrorCode PRODUCT_CATEGORY_NOT_EXISTS = new ErrorCode(1_030_501_000, "产品分类不存在");
    ErrorCode PRODUCT_CATEGORY_EXITS_CHILDREN = new ErrorCode(1_030_501_001, "存在存在子产品分类，无法删除");
    ErrorCode PRODUCT_CATEGORY_PARENT_NOT_EXITS = new ErrorCode(1_030_501_002,"父级产品分类不存在");
    ErrorCode PRODUCT_CATEGORY_PARENT_ERROR = new ErrorCode(1_030_501_003, "不能设置自己为父产品分类");
    ErrorCode PRODUCT_CATEGORY_NAME_DUPLICATE = new ErrorCode(1_030_501_004, "已经存在该分类名称的产品分类");
    ErrorCode PRODUCT_CATEGORY_PARENT_IS_CHILD = new ErrorCode(1_030_501_005, "不能设置自己的子分类为父分类");
    ErrorCode PRODUCT_CATEGORY_EXITS_PRODUCT = new ErrorCode(1_030_502_002, "存在产品使用该分类，无法删除");

    // ========== ERP 产品单位 1-030-502-000 ==========
    ErrorCode PRODUCT_UNIT_NOT_EXISTS = new ErrorCode(1_030_502_000, "产品单位不存在");
    ErrorCode PRODUCT_UNIT_NAME_DUPLICATE = new ErrorCode(1_030_502_001, "已存在该名字的产品单位");
    ErrorCode PRODUCT_UNIT_EXITS_PRODUCT = new ErrorCode(1_030_502_002, "存在产品使用该单位，无法删除");

    // ========== ERP 结算账户 1-030-600-000 ==========
    ErrorCode ACCOUNT_NOT_EXISTS = new ErrorCode(1_030_600_000, "结算账户不存在");
    ErrorCode ACCOUNT_NOT_ENABLE = new ErrorCode(1_030_600_001, "结算账户({})未启用");

    // ========== ERP 付款单 1-030-601-000 ==========
    ErrorCode FINANCE_PAYMENT_NOT_EXISTS = new ErrorCode(1_030_601_000, "付款单不存在");
    ErrorCode FINANCE_PAYMENT_DELETE_FAIL_APPROVE = new ErrorCode(1_030_601_001, "付款单({})已审核，无法删除");
    ErrorCode FINANCE_PAYMENT_PROCESS_FAIL = new ErrorCode(1_030_601_002, "反审核失败，只有已审核的付款单才能反审核");
    ErrorCode FINANCE_PAYMENT_APPROVE_FAIL = new ErrorCode(1_030_601_003, "审核失败，只有未审核的付款单才能审核");
    ErrorCode FINANCE_PAYMENT_NO_EXISTS = new ErrorCode(1_030_601_004, "生成付款单号失败，请重新提交");
    ErrorCode FINANCE_PAYMENT_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_601_005, "付款单({})已审核，无法修改");

    // ========== ERP 收款单 1-030-602-000 ==========
    ErrorCode FINANCE_RECEIPT_NOT_EXISTS = new ErrorCode(1_030_602_000, "收款单不存在");
    ErrorCode FINANCE_RECEIPT_DELETE_FAIL_APPROVE = new ErrorCode(1_030_602_001, "收款单({})已审核，无法删除");
    ErrorCode FINANCE_RECEIPT_PROCESS_FAIL = new ErrorCode(1_030_602_002, "反审核失败，只有已审核的收款单才能反审核");
    ErrorCode FINANCE_RECEIPT_APPROVE_FAIL = new ErrorCode(1_030_602_003, "审核失败，只有未审核的收款单才能审核");
    ErrorCode FINANCE_RECEIPT_NO_EXISTS = new ErrorCode(1_030_602_004, "生成收款单号失败，请重新提交");
    ErrorCode FINANCE_RECEIPT_UPDATE_FAIL_APPROVE = new ErrorCode(1_030_602_005, "收款单({})已审核，无法修改");
    ErrorCode FINANCE_RECEIPT_PRICE_EXCEED_UNPAID = new ErrorCode(1_030_602_006, "本次收款({})超过未收余额({})，不允许超收");
    ErrorCode FINANCE_RECEIPT_PRICE_MUST_POSITIVE = new ErrorCode(1_030_602_007, "本次收款合计必须大于 0，不能保存空收款单");
    ErrorCode FINANCE_RECEIPT_BIZ_SETTLED = new ErrorCode(1_030_602_008, "单据已结清（未收余额为 0），不能再收款");

    // ========== ERP 直运 1-030-411-000 ==========
    ErrorCode DROPSHIP_WAREHOUSE_NOT_EXISTS = new ErrorCode(1_030_411_000, "未配置直发仓，无法直发过账");
    ErrorCode DROPSHIP_SALE_NOT_APPROVE = new ErrorCode(1_030_411_001, "直运销售订单未审核，无法操作");
    ErrorCode DROPSHIP_SALE_NOT_DROPSHIP = new ErrorCode(1_030_411_002, "销售订单不是直运模式");
    ErrorCode DROPSHIP_ALREADY_POSTED = new ErrorCode(1_030_411_003, "销售订单已直发过账，请先撤销");
    ErrorCode DROPSHIP_NOT_POSTED = new ErrorCode(1_030_411_004, "销售订单尚未直发过账");
    ErrorCode DROPSHIP_ITEM_SUPPLIER_REQUIRED = new ErrorCode(1_030_411_005, "直运订单行必须指定工厂供应商");
    ErrorCode DROPSHIP_WAREHOUSE_FORBIDDEN_ON_ORDER = new ErrorCode(1_030_411_006, "直运订单行不能填写仓库，直发仓只写在入库/出库行");
    ErrorCode DROPSHIP_PURCHASE_ALREADY_CREATED = new ErrorCode(1_030_411_007, "该销售订单已生成工厂直发采购订单");
    ErrorCode DROPSHIP_PURCHASE_NOT_CREATED = new ErrorCode(1_030_411_008, "请先生成工厂直发采购订单");
    ErrorCode DROPSHIP_POST_STOCK_CHANGED = new ErrorCode(1_030_411_009, "直发过账后直发仓结存发生变化，产品({}) 过账前 {} 过账后 {}");
    ErrorCode WAREHOUSE_DROPSHIP_FORBIDDEN_ON_NORMAL_ORDER = new ErrorCode(1_030_411_010, "普通订单不能使用直发仓");
    ErrorCode PURCHASE_ORDER_DROPSHIP_QTY_LOCKED = new ErrorCode(1_030_411_011, "工厂直发采购单已锁定数量和产品，只能改单价");
    ErrorCode MILESTONE_NOT_EXISTS = new ErrorCode(1_030_411_012, "跟单节点不存在");
    ErrorCode FINANCE_RECEIPT_SALE_ORDER_NOT_APPROVE = new ErrorCode(1_030_411_013, "销售订单未审核，不能登记定金收款");
    ErrorCode DROPSHIP_POSTED_CANNOT_UNAPPROVE_PURCHASE = new ErrorCode(1_030_411_014, "销售订单已直发过账，不能反审工厂直发采购单");
    ErrorCode DROPSHIP_SALE_ACCOUNT_REQUIRED = new ErrorCode(1_030_411_015, "该订单未选择结算账户，请先补充");
    ErrorCode SALE_ORDER_MILESTONE_NOT_APPROVE = new ErrorCode(1_030_411_016, "订单尚未审批，不能维护跟单节点");
    ErrorCode DROPSHIP_ITEM_SUPPLIER_PRODUCT_EMPTY = new ErrorCode(1_030_411_017, "产品【{}】尚未维护供货关系，请先在供应商档案维护供货产品");
    ErrorCode DROPSHIP_ITEM_SUPPLIER_PRODUCT_MISMATCH = new ErrorCode(1_030_411_018, "产品【{}】与所选工厂不匹配，请选择供应该产品的工厂");

    // ========== ERP 导入 1-030-700-000 ==========
    ErrorCode ERP_IMPORT_LIST_IS_EMPTY = new ErrorCode(1_030_700_000, "导入列表不能为空");

}
