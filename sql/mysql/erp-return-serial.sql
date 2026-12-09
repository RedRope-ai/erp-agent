-- 销售退货 / 采购退货明细记录序列号。审核时按这些号改序列号状态。
-- 在已有库上执行一次即可，重复执行不会重复加列。
SET NAMES utf8mb4;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_return_items ADD COLUMN serial_nos varchar(2048) NULL DEFAULT NULL COMMENT ''序列号，逗号分隔'' AFTER remark',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_return_items' AND column_name = 'serial_nos'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_return_items ADD COLUMN serial_nos varchar(2048) NULL DEFAULT NULL COMMENT ''序列号，逗号分隔'' AFTER remark',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_return_items' AND column_name = 'serial_nos'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;
