-- Phase 2：关单/短结、批次、序列号、出入库反审原因。
-- 导入顺序（在 Phase 1 之后）：
--   sql/mysql/ruoyi-vue-pro.sql
--   sql/mysql/erp-schema-from-do.sql
--   sql/mysql/erp-phase0-menu-scope.sql
--   sql/mysql/erp-phase1-stock-three-qty.sql
--   sql/mysql/erp-phase2-batch-serial.sql
--   sql/mysql/erp-phase2-batch-serial-menu.sql
--   sql/mysql/erp-phase2-doc-no-unique.sql
--   sql/mysql/erp-phase2.5-product-flag.sql
--   sql/mysql/erp-demo-data.sql
-- 已按最新 erp-schema-from-do.sql 重建的库不必再跑本脚本（结构已含这些列和表）。
SET NAMES utf8mb4;

ALTER TABLE `erp_sale_order`
  ADD COLUMN `closed_count` decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '关单数量' AFTER `return_count`;

ALTER TABLE `erp_sale_order_items`
  ADD COLUMN `closed_count` decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '关单数量' AFTER `return_count`;

ALTER TABLE `erp_purchase_order`
  ADD COLUMN `closed_count` decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '关单数量' AFTER `return_count`;

ALTER TABLE `erp_purchase_order_items`
  ADD COLUMN `closed_count` decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '关单数量' AFTER `return_count`;

ALTER TABLE `erp_sale_out`
  ADD COLUMN `audit_reason` varchar(512) NULL DEFAULT NULL COMMENT '反审原因' AFTER `remark`;

ALTER TABLE `erp_purchase_in`
  ADD COLUMN `audit_reason` varchar(512) NULL DEFAULT NULL COMMENT '反审原因' AFTER `remark`;

ALTER TABLE `erp_sale_out_items`
  ADD COLUMN `batch_no` varchar(64) NULL DEFAULT NULL COMMENT '批次号' AFTER `remark`,
  ADD COLUMN `serial_nos` varchar(2048) NULL DEFAULT NULL COMMENT '序列号，逗号分隔' AFTER `batch_no`,
  ADD COLUMN `batch_allocations` varchar(2048) NULL DEFAULT NULL COMMENT '批次扣减明细 JSON' AFTER `serial_nos`;

ALTER TABLE `erp_purchase_in_items`
  ADD COLUMN `batch_no` varchar(64) NULL DEFAULT NULL COMMENT '批次号' AFTER `remark`,
  ADD COLUMN `serial_nos` varchar(2048) NULL DEFAULT NULL COMMENT '序列号，逗号分隔' AFTER `batch_no`,
  ADD COLUMN `batch_allocations` varchar(2048) NULL DEFAULT NULL COMMENT '批次增加明细 JSON' AFTER `serial_nos`;

ALTER TABLE `erp_stock_record`
  ADD COLUMN `batch_no` varchar(64) NULL DEFAULT NULL COMMENT '批次号' AFTER `biz_no`;

CREATE TABLE IF NOT EXISTS `erp_stock_batch` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `product_id` bigint NOT NULL COMMENT '产品编号',
  `warehouse_id` bigint NOT NULL COMMENT '仓库编号',
  `batch_no` varchar(64) NOT NULL COMMENT '批次号',
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '批次现存量',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_stock_batch` (`tenant_id`, `product_id`, `warehouse_id`, `batch_no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP 库存批次';

CREATE TABLE IF NOT EXISTS `erp_serial_number` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `serial_no` varchar(128) NOT NULL COMMENT '序列号',
  `product_id` bigint NOT NULL COMMENT '产品编号',
  `warehouse_id` bigint NULL DEFAULT NULL COMMENT '仓库编号',
  `batch_no` varchar(64) NULL DEFAULT NULL COMMENT '批次号',
  `status` int NOT NULL COMMENT '状态：10在库 20预占 30已售 40已退',
  `biz_type` int NULL DEFAULT NULL COMMENT '最近业务类型',
  `biz_id` bigint NULL DEFAULT NULL COMMENT '最近业务编号',
  `biz_item_id` bigint NULL DEFAULT NULL COMMENT '最近业务项编号',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_serial_number` (`tenant_id`, `product_id`, `serial_no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP 序列号';
