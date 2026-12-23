-- 外贸直运阶段 3：直运订单与直发过账字段、业务模式字典。
-- 可重复执行。导入顺序：erp-dropship-0-master.sql 之后。
SET NAMES utf8mb4;

-- ========== 销售订单头 ==========
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN business_mode int NOT NULL DEFAULT 10 COMMENT ''业务模式：10 普通 / 20 直运'' AFTER remark',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'business_mode'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN quotation_id bigint NULL DEFAULT NULL COMMENT ''来源报价单'' AFTER business_mode',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'quotation_id'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN dropship_posted bit(1) NOT NULL DEFAULT b''0'' COMMENT ''是否已直发过账'' AFTER quotation_id',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'dropship_posted'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN dropship_out_id bigint NULL DEFAULT NULL COMMENT ''直发过账生成的销售出库单'' AFTER dropship_posted',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'dropship_out_id'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN dropship_in_ids varchar(512) NULL DEFAULT NULL COMMENT ''直发过账生成的采购入库单，逗号分隔'' AFTER dropship_out_id',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'dropship_in_ids'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN trade_term varchar(32) NULL DEFAULT NULL COMMENT ''贸易条款，如 FOB/CIF'' AFTER dropship_in_ids',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'trade_term'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN port_name varchar(64) NULL DEFAULT NULL COMMENT ''港口'' AFTER trade_term',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'port_name'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN currency varchar(16) NULL DEFAULT NULL COMMENT ''成交币种'' AFTER port_name',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'currency'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN exchange_rate decimal(24,6) NULL DEFAULT NULL COMMENT ''汇率快照'' AFTER currency',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'exchange_rate'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- ========== 销售订单行 ==========
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order_items ADD COLUMN supplier_id bigint NULL DEFAULT NULL COMMENT ''直运行指定工厂'' AFTER warehouse_id',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order_items' AND column_name = 'supplier_id'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order_items ADD COLUMN quotation_item_id bigint NULL DEFAULT NULL COMMENT ''来源报价行'' AFTER supplier_id',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order_items' AND column_name = 'quotation_item_id'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order_items ADD COLUMN foreign_price decimal(24,6) NULL DEFAULT NULL COMMENT ''外币成交价'' AFTER product_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order_items' AND column_name = 'foreign_price'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- ========== 采购订单头 ==========
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_order ADD COLUMN business_mode int NOT NULL DEFAULT 10 COMMENT ''业务模式：10 普通 / 20 直运'' AFTER remark',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_order' AND column_name = 'business_mode'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_order ADD COLUMN sale_order_id bigint NULL DEFAULT NULL COMMENT ''来源销售订单'' AFTER business_mode',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_order' AND column_name = 'sale_order_id'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_order ADD COLUMN factory_direct bit(1) NOT NULL DEFAULT b''0'' COMMENT ''工厂直发'' AFTER sale_order_id',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_order' AND column_name = 'factory_direct'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_order ADD COLUMN dropship_locked bit(1) NOT NULL DEFAULT b''0'' COMMENT ''直运分录锁定：禁止改数量/产品'' AFTER factory_direct',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_order' AND column_name = 'dropship_locked'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_order_items ADD COLUMN sale_order_item_id bigint NULL DEFAULT NULL COMMENT ''来源销售订单行'' AFTER warehouse_id',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_order_items' AND column_name = 'sale_order_item_id'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- ========== 入库 / 出库头 ==========
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_in ADD COLUMN business_mode int NOT NULL DEFAULT 10 COMMENT ''业务模式：10 普通 / 20 直运'' AFTER remark',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_in' AND column_name = 'business_mode'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_out ADD COLUMN business_mode int NOT NULL DEFAULT 10 COMMENT ''业务模式：10 普通 / 20 直运'' AFTER remark',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_out' AND column_name = 'business_mode'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 字典：业务模式。id 665 / 3200–3201
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`,
                                `updater`, `update_time`, `deleted`, `deleted_time`)
SELECT 665, 'ERP 业务模式', 'erp_business_mode', 0, 'ErpBusinessModeEnum：10 普通 / 20 直运',
       '1', NOW(), '1', NOW(), b'0', '1970-01-01 00:00:00'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_type` WHERE `id` = 665 OR `type` = 'erp_business_mode');

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3200, 10, '普通', '10', 'erp_business_mode', 0, 'info', '', '自有仓预占/在途',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3200);

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3201, 20, '直运', '20', 'erp_business_mode', 0, 'success', '', '工厂直发，货不进自有仓',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3201);
