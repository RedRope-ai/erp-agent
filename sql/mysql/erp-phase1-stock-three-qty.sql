-- Phase 1：库存三量、订单行仓库、产品+仓库唯一约束。
-- 导入顺序（在 Phase 0 之后）：
--   sql/mysql/ruoyi-vue-pro.sql
--   sql/mysql/erp-schema-from-do.sql
--   sql/mysql/erp-phase0-menu-scope.sql
--   sql/mysql/erp-phase1-stock-three-qty.sql
-- 已按最新 erp-schema-from-do.sql 重建的库不必再跑本脚本（结构已含这些列和唯一约束）。
SET NAMES utf8mb4;

-- 同一租户、同一产品+仓库只保留一行，避免唯一约束失败。
DELETE s1 FROM `erp_stock` s1
INNER JOIN `erp_stock` s2
  ON s1.`product_id` = s2.`product_id`
 AND s1.`warehouse_id` = s2.`warehouse_id`
 AND s1.`tenant_id` = s2.`tenant_id`
 AND s1.`deleted` = s2.`deleted`
 AND s1.`id` > s2.`id`;

ALTER TABLE `erp_stock`
  ADD COLUMN `reserved_count` decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '预占数量' AFTER `count`,
  ADD COLUMN `in_transit_count` decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '在途数量' AFTER `reserved_count`;

ALTER TABLE `erp_stock`
  DROP INDEX `idx_erp_stock_product_warehouse`,
  ADD UNIQUE KEY `uk_erp_stock_product_warehouse` (`product_id`, `warehouse_id`, `tenant_id`, `deleted`);

ALTER TABLE `erp_purchase_order_items`
  ADD COLUMN `warehouse_id` bigint NULL DEFAULT NULL COMMENT '仓库编号' AFTER `order_id`;

ALTER TABLE `erp_sale_order_items`
  ADD COLUMN `warehouse_id` bigint NULL DEFAULT NULL COMMENT '仓库编号' AFTER `order_id`;
