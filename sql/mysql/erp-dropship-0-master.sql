-- 外贸直运阶段 0：直发仓标记、供应商类型、客户国别/币种、供应商类型字典。
-- 可重复执行。导入顺序：erp-schema-from-do 之后、erp-dropship-demo 之前。
SET NAMES utf8mb4;

-- 仓库：直发仓标记
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_warehouse ADD COLUMN dropship_flag bit(1) NOT NULL DEFAULT b''0'' COMMENT ''是否直发仓：外贸直运虚拟仓，货不进自有仓'' AFTER default_status',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_warehouse' AND column_name = 'dropship_flag'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 供应商：10 工厂 / 20 货代 / 30 其他
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_supplier ADD COLUMN supplier_type int NOT NULL DEFAULT 10 COMMENT ''供应商类型：10 工厂 / 20 货代 / 30 其他'' AFTER status',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_supplier' AND column_name = 'supplier_type'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 客户：国别、结算币种（报价常用文本）
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_customer ADD COLUMN country varchar(64) NULL DEFAULT NULL COMMENT ''国别'' AFTER bank_address',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_customer' AND column_name = 'country'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_customer ADD COLUMN currency varchar(16) NULL DEFAULT NULL COMMENT ''结算币种，如 USD/EUR/JPY'' AFTER country',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_customer' AND column_name = 'currency'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 字典：供应商类型。id 664 / 3196–3198，避开序列号状态 663 / 3192–3195
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`,
                                `updater`, `update_time`, `deleted`, `deleted_time`)
SELECT 664, 'ERP 供应商类型', 'erp_supplier_type', 0, 'ErpSupplierTypeEnum：10 工厂 / 20 货代 / 30 其他',
       '1', NOW(), '1', NOW(), b'0', '1970-01-01 00:00:00'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_type` WHERE `id` = 664 OR `type` = 'erp_supplier_type');

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3196, 10, '工厂', '10', 'erp_supplier_type', 0, 'primary', '', '工厂直发采购',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3196);

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3197, 20, '货代', '20', 'erp_supplier_type', 0, 'warning', '', '运费费率表关联供应商',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3197);

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3198, 30, '其他', '30', 'erp_supplier_type', 0, 'info', '', '',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3198);
