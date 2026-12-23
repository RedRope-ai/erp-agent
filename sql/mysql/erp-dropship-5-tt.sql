-- 外贸直运阶段 5：T/T 定金/尾款字段、付款条款字典；已审收付款重算。
-- 可重复执行。导入顺序：erp-dropship-4-milestone.sql 之后。
SET NAMES utf8mb4;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN payment_term int NULL DEFAULT NULL COMMENT ''付款条款：10 T/T定金尾款 / 20 全款 / 30 其它'' AFTER exchange_rate',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'payment_term'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN deposit_ratio decimal(24,6) NULL DEFAULT NULL COMMENT ''定金比例，百分比'' AFTER payment_term',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'deposit_ratio'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN deposit_due_date datetime NULL DEFAULT NULL COMMENT ''定金到期日'' AFTER deposit_ratio',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'deposit_due_date'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN balance_due_date datetime NULL DEFAULT NULL COMMENT ''尾款到期日'' AFTER deposit_due_date',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'balance_due_date'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_sale_order ADD COLUMN receipt_price decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT ''已审收款（挂本订单）'' AFTER deposit_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_sale_order' AND column_name = 'receipt_price'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := (
  SELECT IF(COUNT(*) = 0,
    'ALTER TABLE erp_purchase_order ADD COLUMN payment_price decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT ''已审付款（挂本订单）'' AFTER deposit_price',
    'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'erp_purchase_order' AND column_name = 'payment_price'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- 字典：付款条款。id 667 / 3220–3222
INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`,
                                `updater`, `update_time`, `deleted`, `deleted_time`)
SELECT 667, 'ERP 付款条款', 'erp_payment_term_type', 0, '10 T/T定金尾款 / 20 全款 / 30 其它',
       '1', NOW(), '1', NOW(), b'0', '1970-01-01 00:00:00'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_type` WHERE `id` = 667 OR `type` = 'erp_payment_term_type');

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3220, 10, 'T/T 定金+尾款', '10', 'erp_payment_term_type', 0, 'primary', '', '',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3220);

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3221, 20, '全款', '20', 'erp_payment_term_type', 0, 'success', '', '',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3221);

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3222, 30, '其它', '30', 'erp_payment_term_type', 0, 'info', '', '',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3222);

-- 历史重算：出库/退货已收只统计已审核收款；入库/退货已付只统计已审核付款
UPDATE erp_sale_out o
SET o.receipt_price = IFNULL((
  SELECT SUM(i.receipt_price)
  FROM erp_finance_receipt_item i
  INNER JOIN erp_finance_receipt r ON r.id = i.receipt_id AND r.deleted = 0 AND r.status = 20
  WHERE i.deleted = 0 AND i.biz_type = 21 AND i.biz_id = o.id
), 0)
WHERE o.deleted = 0;

UPDATE erp_sale_return o
SET o.refund_price = IFNULL((
  SELECT SUM(i.receipt_price)
  FROM erp_finance_receipt_item i
  INNER JOIN erp_finance_receipt r ON r.id = i.receipt_id AND r.deleted = 0 AND r.status = 20
  WHERE i.deleted = 0 AND i.biz_type = 22 AND i.biz_id = o.id
), 0) * -1
WHERE o.deleted = 0;

UPDATE erp_sale_order o
SET o.receipt_price = IFNULL((
  SELECT SUM(i.receipt_price)
  FROM erp_finance_receipt_item i
  INNER JOIN erp_finance_receipt r ON r.id = i.receipt_id AND r.deleted = 0 AND r.status = 20
  WHERE i.deleted = 0 AND i.biz_type = 20 AND i.biz_id = o.id
), 0)
WHERE o.deleted = 0;

UPDATE erp_purchase_in o
SET o.payment_price = IFNULL((
  SELECT SUM(i.payment_price)
  FROM erp_finance_payment_item i
  INNER JOIN erp_finance_payment p ON p.id = i.payment_id AND p.deleted = 0 AND p.status = 20
  WHERE i.deleted = 0 AND i.biz_type = 11 AND i.biz_id = o.id
), 0)
WHERE o.deleted = 0;

UPDATE erp_purchase_return o
SET o.refund_price = IFNULL((
  SELECT SUM(i.payment_price)
  FROM erp_finance_payment_item i
  INNER JOIN erp_finance_payment p ON p.id = i.payment_id AND p.deleted = 0 AND p.status = 20
  WHERE i.deleted = 0 AND i.biz_type = 12 AND i.biz_id = o.id
), 0) * -1
WHERE o.deleted = 0;
