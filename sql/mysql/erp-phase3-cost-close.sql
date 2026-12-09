-- Phase 3 第二段：期初成本、退货成本、关账、毛利依赖的表字段。
-- 导入顺序：在 sql/mysql/erp-phase3-cost.sql 之后执行。可重复执行。
SET NAMES utf8mb4;

-- 坑 1：现有库存按档案采购价填一次期初成本，避免「成本 0、毛利 100%」
UPDATE erp_stock s
    INNER JOIN erp_product p ON p.id = s.product_id AND p.deleted = b'0' AND p.tenant_id = s.tenant_id
SET s.unit_cost = IFNULL(p.purchase_price, 0)
WHERE s.deleted = b'0'
  AND s.count > 0
  AND IFNULL(s.unit_cost, 0) = 0;

-- 销售退货行成本
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_return_items ADD COLUMN cost_price decimal(24,6) DEFAULT NULL COMMENT ''退货单位成本'' AFTER remark',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_return_items' AND column_name = 'cost_price'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_return_items ADD COLUMN cost_amount decimal(24,6) DEFAULT NULL COMMENT ''退货成本金额'' AFTER cost_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_return_items' AND column_name = 'cost_amount'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 采购退货行成本
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_return_items ADD COLUMN cost_price decimal(24,6) DEFAULT NULL COMMENT ''退货单位成本'' AFTER remark',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_return_items' AND column_name = 'cost_price'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_return_items ADD COLUMN cost_amount decimal(24,6) DEFAULT NULL COMMENT ''退货成本金额'' AFTER cost_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_return_items' AND column_name = 'cost_amount'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 期间关账
CREATE TABLE IF NOT EXISTS `erp_stock_period_close` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `period` varchar(7) NOT NULL COMMENT '期间，yyyy-MM',
  `closed` bit(1) NOT NULL DEFAULT b'1' COMMENT '是否已关账',
  `closed_time` datetime NULL DEFAULT NULL COMMENT '关账时间',
  `closed_by` bigint NULL DEFAULT NULL COMMENT '关账人',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_stock_period_close` (`period`, `tenant_id`, `deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP 库存期间关账';

-- 库存(617) 下关账页。ID 从 25510 起，避开批次/序列号 25501-25504。
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25510, '期间关账', '', 2, 9, 617, 'period', 'ep:lock',
       'erp/stock/period/index', 'ErpStockPeriod', 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25510);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25511, '关账查询', 'erp:stock-period:query', 3, 1, 25510, '', '',
       '', NULL, 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25511);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25512, '关账', 'erp:stock-period:close', 3, 2, 25510, '', '',
       '', NULL, 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25512);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25513, '反关账', 'erp:stock-period:open', 3, 3, 25510, '', '',
       '', NULL, 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25513);
