-- Phase 3 第一段：仓库行单位成本 + 入库加权 + 出库/台账成本快照。
-- 导入顺序：在 Phase 2.5 之后执行。可重复执行。
-- 本文件不含费用分摊、关账、退货成本、毛利页。
SET NAMES utf8mb4;

-- erp_stock.unit_cost
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_stock ADD COLUMN unit_cost decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT ''单位成本（仓库行移动加权）'' AFTER in_transit_count',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_stock' AND column_name = 'unit_cost'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- erp_stock_record 成本快照
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_stock_record ADD COLUMN cost_price decimal(24,6) DEFAULT NULL COMMENT ''本次单位成本快照'' AFTER batch_no',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_stock_record' AND column_name = 'cost_price'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_stock_record ADD COLUMN cost_amount decimal(24,6) DEFAULT NULL COMMENT ''本次成本金额'' AFTER cost_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_stock_record' AND column_name = 'cost_amount'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 销售出库行
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_out_items ADD COLUMN cost_price decimal(24,6) DEFAULT NULL COMMENT ''出库单位成本'' AFTER batch_allocations',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_out_items' AND column_name = 'cost_price'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_out_items ADD COLUMN cost_amount decimal(24,6) DEFAULT NULL COMMENT ''出库成本金额'' AFTER cost_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_out_items' AND column_name = 'cost_amount'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 采购入库行（反审倒回加权用；本段等于入库单价，费用分摊后再覆盖）
SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_in_items ADD COLUMN cost_price decimal(24,6) DEFAULT NULL COMMENT ''入库单位成本'' AFTER batch_allocations',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_in_items' AND column_name = 'cost_price'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_in_items ADD COLUMN cost_amount decimal(24,6) DEFAULT NULL COMMENT ''入库成本金额'' AFTER cost_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_in_items' AND column_name = 'cost_amount'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;
