-- Phase 2.5：产品级批次/序列号开关。
-- 导入顺序（在 Phase 2 之后）：
--   sql/mysql/erp-phase2.5-product-flag.sql
--   sql/mysql/erp-demo-data.sql
-- MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，用 information_schema 判断保证可重复执行。
SET NAMES utf8mb4;

-- erp_product 增加批次/序列号管理开关
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_product ADD COLUMN batch_enabled bit(1) NOT NULL DEFAULT b''0'' COMMENT ''是否启用批次管理：入库必须填批次号'' AFTER weight',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_product' AND column_name = 'batch_enabled'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_product ADD COLUMN serial_enabled bit(1) NOT NULL DEFAULT b''0'' COMMENT ''是否启用序列号管理：出入库必须逐个登记序列号'' AFTER batch_enabled',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_product' AND column_name = 'serial_enabled'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 现有八宝粥：开批次、关序列号
UPDATE erp_product SET batch_enabled = b'1', serial_enabled = b'0' WHERE id = 1 AND tenant_id = 1;
