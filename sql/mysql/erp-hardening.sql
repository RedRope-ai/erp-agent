-- 安全库存字段、库存预警/收发存菜单。已有库执行一次即可。
SET NAMES utf8mb4;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_product ADD COLUMN min_stock decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT ''安全库存，现存量低于该值进入预警'' AFTER min_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_product' AND column_name = 'min_stock'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 库存(617) 下预警、收发存。ID 从 25520 起，避开关账 25510-25513。
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25520, '库存预警', 'erp:stock-warning:query', 2, 10, 617, 'warning', 'ep:warning',
       'erp/stock/warning/index', 'ErpStockWarning', 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25520);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25521, '收发存汇总', 'erp:stock-report:query', 2, 11, 617, 'report', 'ep:data-analysis',
       'erp/stock/report/index', 'ErpStockReport', 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25521);
