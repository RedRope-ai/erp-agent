-- Phase 0 菜单范围。在导入 sql/mysql/ruoyi-vue-pro.sql 之后执行。
-- 登录菜单来自 system_menu，超级管理员也会走 MenuServiceImpl.filterDisableMenus。
-- status = 1 表示停用。停用父菜单后，子菜单和按钮一并从登录菜单里消失。
-- 这里只停菜单，不改 yudao-module-erp 里的代码，采购退货、调拨等上游功能仍在。
-- 不启用 WMS（菜单 1348）以及商城、CRM、MES、IoT、AI 等其它一级菜单。

-- 一级菜单只保留「系统管理」(1) 和「ERP 系统」(597)。
-- yudao-module-infra 仍在服务端依赖里（文件上传等），但不把「基础设施」菜单打开。
UPDATE `system_menu`
SET `status` = 1
WHERE `parent_id` = 0
  AND `id` NOT IN (1, 597)
  AND `deleted` = b'0';

-- ERP 里只留下采购入库、销售出库闭环要用的页面：
-- 产品 / 分类 / 单位、仓库、库存、出入库明细、供应商、采购订单、采购入库、
-- 客户、销售订单、销售出库、结算账户、ERP 首页。
-- 其它入库、其它出库、调拨、盘点、采购退货、销售退货、付款单、收款单先停用。
UPDATE `system_menu`
SET `status` = 1
WHERE `id` IN (630, 644, 658, 665, 693, 714, 721, 728)
  AND `deleted` = b'0';
