-- ERP 表结构，按 master-jdk17 上 yudao-module-erp 的 DO 字段整理。
-- 开源 sql/mysql/ruoyi-vue-pro.sql 只有 ERP 菜单和字典，没有这些 CREATE TABLE。
-- 官方文档里的 erp SQL 压缩包不在开源仓库中，这里不使用那份脚本。
-- 字符串长度、decimal(24,6)、普通索引是为了能启动而取的保守定义，可能和未公开的官方脚本不一致。
-- 每张表额外有 tenant_id：实体没有该字段，但 TenantDatabaseInterceptor 对未标 @TenantIgnore 的表会拼上租户条件。
-- erp_stock：count 现存量、reserved_count 预占、in_transit_count 在途、unit_cost 仓库行移动加权。可用量不落库，available = count - reserved_count。
-- 唯一约束 (product_id, warehouse_id, tenant_id, deleted) 防止同一租户产品+仓库并发插入两行。
SET NAMES utf8mb4;

DROP TABLE IF EXISTS `erp_account`;
CREATE TABLE `erp_account` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(255) NULL DEFAULT NULL,
  `no` varchar(64) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `sort` int NULL DEFAULT NULL,
  `default_status` bit(1) NOT NULL DEFAULT b'0',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_customer`;
CREATE TABLE `erp_customer` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(255) NULL DEFAULT NULL,
  `contact` varchar(64) NULL DEFAULT NULL,
  `mobile` varchar(64) NULL DEFAULT NULL,
  `telephone` varchar(64) NULL DEFAULT NULL,
  `email` varchar(255) NULL DEFAULT NULL,
  `fax` varchar(64) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `sort` int NULL DEFAULT NULL,
  `tax_no` varchar(64) NULL DEFAULT NULL,
  `tax_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `bank_name` varchar(255) NULL DEFAULT NULL,
  `bank_account` varchar(64) NULL DEFAULT NULL,
  `bank_address` varchar(1024) NULL DEFAULT NULL,
  `country` varchar(64) NULL DEFAULT NULL COMMENT '国别',
  `currency` varchar(16) NULL DEFAULT NULL COMMENT '结算币种，如 USD/EUR/JPY',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_finance_payment`;
CREATE TABLE `erp_finance_payment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `payment_time` datetime NULL DEFAULT NULL,
  `finance_user_id` bigint NULL DEFAULT NULL,
  `supplier_id` bigint NULL DEFAULT NULL,
  `account_id` bigint NULL DEFAULT NULL,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `payment_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_finance_payment_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_finance_payment_item`;
CREATE TABLE `erp_finance_payment_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `payment_id` bigint NULL DEFAULT NULL,
  `biz_type` int NULL DEFAULT NULL,
  `biz_id` bigint NULL DEFAULT NULL,
  `biz_no` varchar(64) NULL DEFAULT NULL,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `paid_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `payment_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_finance_receipt`;
CREATE TABLE `erp_finance_receipt` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `receipt_time` datetime NULL DEFAULT NULL,
  `finance_user_id` bigint NULL DEFAULT NULL,
  `customer_id` bigint NULL DEFAULT NULL,
  `account_id` bigint NULL DEFAULT NULL,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `receipt_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_finance_receipt_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_finance_receipt_item`;
CREATE TABLE `erp_finance_receipt_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `receipt_id` bigint NULL DEFAULT NULL,
  `biz_type` int NULL DEFAULT NULL,
  `biz_id` bigint NULL DEFAULT NULL,
  `biz_no` varchar(64) NULL DEFAULT NULL,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `receipted_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `receipt_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_product`;
CREATE TABLE `erp_product` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(255) NULL DEFAULT NULL,
  `bar_code` varchar(64) NULL DEFAULT NULL,
  `category_id` bigint NULL DEFAULT NULL,
  `unit_id` bigint NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `standard` varchar(255) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `expiry_day` int NULL DEFAULT NULL,
  `weight` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `batch_enabled` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否启用批次管理：入库必须填批次号',
  `serial_enabled` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否启用序列号管理：出入库必须逐个登记序列号',
  `purchase_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `sale_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `min_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `min_stock` decimal(24,6) NOT NULL DEFAULT 0.000000 COMMENT '安全库存，现存量低于该值进入预警',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_product_category`;
CREATE TABLE `erp_product_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `parent_id` bigint NULL DEFAULT NULL,
  `name` varchar(255) NULL DEFAULT NULL,
  `code` varchar(64) NULL DEFAULT NULL,
  `sort` int NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_product_unit`;
CREATE TABLE `erp_product_unit` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(255) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_purchase_in`;
CREATE TABLE `erp_purchase_in` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `supplier_id` bigint NULL DEFAULT NULL,
  `account_id` bigint NULL DEFAULT NULL,
  `in_time` datetime NULL DEFAULT NULL,
  `order_id` bigint NULL DEFAULT NULL,
  `order_no` varchar(64) NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `payment_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `other_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `business_mode` int NOT NULL DEFAULT 10 COMMENT '业务模式：10 普通 / 20 直运',
  `audit_reason` varchar(512) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_purchase_in_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_purchase_in_items`;
CREATE TABLE `erp_purchase_in_items` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `in_id` bigint NULL DEFAULT NULL,
  `order_item_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `batch_no` varchar(64) NULL DEFAULT NULL,
  `serial_nos` varchar(2048) NULL DEFAULT NULL,
  `batch_allocations` varchar(2048) NULL DEFAULT NULL,
  `cost_price` decimal(24,6) DEFAULT NULL,
  `cost_amount` decimal(24,6) DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_purchase_order`;
CREATE TABLE `erp_purchase_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `supplier_id` bigint NULL DEFAULT NULL,
  `account_id` bigint NULL DEFAULT NULL,
  `order_time` datetime NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `deposit_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `payment_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `business_mode` int NOT NULL DEFAULT 10 COMMENT '业务模式：10 普通 / 20 直运',
  `sale_order_id` bigint NULL DEFAULT NULL,
  `factory_direct` bit(1) NOT NULL DEFAULT b'0',
  `dropship_locked` bit(1) NOT NULL DEFAULT b'0',
  `in_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `return_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `closed_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_purchase_order_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_purchase_order_items`;
CREATE TABLE `erp_purchase_order_items` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `order_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `sale_order_item_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `in_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `return_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `closed_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_purchase_return`;
CREATE TABLE `erp_purchase_return` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `supplier_id` bigint NULL DEFAULT NULL,
  `account_id` bigint NULL DEFAULT NULL,
  `return_time` datetime NULL DEFAULT NULL,
  `order_id` bigint NULL DEFAULT NULL,
  `order_no` varchar(64) NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `refund_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `other_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_purchase_return_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_purchase_return_items`;
CREATE TABLE `erp_purchase_return_items` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `return_id` bigint NULL DEFAULT NULL,
  `order_item_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `serial_nos` varchar(2048) NULL DEFAULT NULL COMMENT '序列号，逗号分隔',
  `cost_price` decimal(24,6) DEFAULT NULL COMMENT '退货单位成本',
  `cost_amount` decimal(24,6) DEFAULT NULL COMMENT '退货成本金额',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_sale_order`;
CREATE TABLE `erp_sale_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `customer_id` bigint NULL DEFAULT NULL,
  `account_id` bigint NULL DEFAULT NULL,
  `sale_user_id` bigint NULL DEFAULT NULL,
  `order_time` datetime NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `deposit_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `receipt_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `business_mode` int NOT NULL DEFAULT 10 COMMENT '业务模式：10 普通 / 20 直运',
  `quotation_id` bigint NULL DEFAULT NULL,
  `dropship_posted` bit(1) NOT NULL DEFAULT b'0',
  `dropship_out_id` bigint NULL DEFAULT NULL,
  `dropship_in_ids` varchar(512) NULL DEFAULT NULL,
  `trade_term` varchar(32) NULL DEFAULT NULL,
  `port_name` varchar(64) NULL DEFAULT NULL,
  `currency` varchar(16) NULL DEFAULT NULL,
  `exchange_rate` decimal(24,6) NULL DEFAULT NULL,
  `payment_term` int NULL DEFAULT NULL,
  `deposit_ratio` decimal(24,6) NULL DEFAULT NULL,
  `deposit_due_date` datetime NULL DEFAULT NULL,
  `balance_due_date` datetime NULL DEFAULT NULL,
  `out_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `return_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `closed_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_sale_order_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_sale_order_items`;
CREATE TABLE `erp_sale_order_items` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `order_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `supplier_id` bigint NULL DEFAULT NULL,
  `quotation_item_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `foreign_price` decimal(24,6) NULL DEFAULT NULL,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `out_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `return_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `closed_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_sale_out`;
CREATE TABLE `erp_sale_out` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `customer_id` bigint NULL DEFAULT NULL,
  `account_id` bigint NULL DEFAULT NULL,
  `sale_user_id` bigint NULL DEFAULT NULL,
  `out_time` datetime NULL DEFAULT NULL,
  `order_id` bigint NULL DEFAULT NULL,
  `order_no` varchar(64) NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `receipt_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `other_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `business_mode` int NOT NULL DEFAULT 10 COMMENT '业务模式：10 普通 / 20 直运',
  `audit_reason` varchar(512) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_sale_out_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_sale_out_items`;
CREATE TABLE `erp_sale_out_items` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `out_id` bigint NULL DEFAULT NULL,
  `order_item_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `batch_no` varchar(64) NULL DEFAULT NULL,
  `serial_nos` varchar(2048) NULL DEFAULT NULL,
  `batch_allocations` varchar(2048) NULL DEFAULT NULL,
  `cost_price` decimal(24,6) DEFAULT NULL,
  `cost_amount` decimal(24,6) DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_sale_return`;
CREATE TABLE `erp_sale_return` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `customer_id` bigint NULL DEFAULT NULL,
  `account_id` bigint NULL DEFAULT NULL,
  `sale_user_id` bigint NULL DEFAULT NULL,
  `return_time` datetime NULL DEFAULT NULL,
  `order_id` bigint NULL DEFAULT NULL,
  `order_no` varchar(64) NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `refund_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `discount_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `other_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_sale_return_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_sale_return_items`;
CREATE TABLE `erp_sale_return_items` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `return_id` bigint NULL DEFAULT NULL,
  `order_item_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `tax_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `serial_nos` varchar(2048) NULL DEFAULT NULL COMMENT '序列号，逗号分隔',
  `cost_price` decimal(24,6) DEFAULT NULL COMMENT '退货单位成本',
  `cost_amount` decimal(24,6) DEFAULT NULL COMMENT '退货成本金额',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock`;
CREATE TABLE `erp_stock` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `product_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `reserved_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `in_transit_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `unit_cost` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_stock_product_warehouse` (`product_id`, `warehouse_id`, `tenant_id`, `deleted`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_check`;
CREATE TABLE `erp_stock_check` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `check_time` datetime NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `status` int NOT NULL COMMENT '状态',
  `remark` varchar(1024) NULL DEFAULT NULL,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_stock_check_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_check_item`;
CREATE TABLE `erp_stock_check_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `check_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `stock_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `actual_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_in`;
CREATE TABLE `erp_stock_in` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `supplier_id` bigint NULL DEFAULT NULL,
  `in_time` datetime NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `status` int NOT NULL COMMENT '状态',
  `remark` varchar(1024) NULL DEFAULT NULL,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_stock_in_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_in_item`;
CREATE TABLE `erp_stock_in_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `in_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_move`;
CREATE TABLE `erp_stock_move` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `move_time` datetime NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `status` int NOT NULL COMMENT '状态',
  `remark` varchar(1024) NULL DEFAULT NULL,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_stock_move_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_move_item`;
CREATE TABLE `erp_stock_move_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `move_id` bigint NULL DEFAULT NULL,
  `from_warehouse_id` bigint NULL DEFAULT NULL,
  `to_warehouse_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_out`;
CREATE TABLE `erp_stock_out` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `no` varchar(64) NULL DEFAULT NULL,
  `customer_id` bigint NULL DEFAULT NULL,
  `out_time` datetime NULL DEFAULT NULL,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `status` int NOT NULL COMMENT '状态',
  `remark` varchar(1024) NULL DEFAULT NULL,
  `file_url` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_stock_out_no` (`tenant_id`, `no`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_out_item`;
CREATE TABLE `erp_stock_out_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `out_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `product_id` bigint NULL DEFAULT NULL,
  `product_unit_id` bigint NULL DEFAULT NULL,
  `product_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_batch`;
CREATE TABLE `erp_stock_batch` (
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

DROP TABLE IF EXISTS `erp_serial_number`;
CREATE TABLE `erp_serial_number` (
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

DROP TABLE IF EXISTS `erp_stock_record`;
CREATE TABLE `erp_stock_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `product_id` bigint NULL DEFAULT NULL,
  `warehouse_id` bigint NULL DEFAULT NULL,
  `count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `total_count` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `biz_type` int NULL DEFAULT NULL,
  `biz_id` bigint NULL DEFAULT NULL,
  `biz_item_id` bigint NULL DEFAULT NULL,
  `biz_no` varchar(64) NULL DEFAULT NULL,
  `batch_no` varchar(64) NULL DEFAULT NULL,
  `cost_price` decimal(24,6) DEFAULT NULL,
  `cost_amount` decimal(24,6) DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_erp_stock_record_biz` (`biz_type`, `biz_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_stock_period_close`;
CREATE TABLE `erp_stock_period_close` (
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

DROP TABLE IF EXISTS `erp_supplier`;
CREATE TABLE `erp_supplier` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(255) NULL DEFAULT NULL,
  `contact` varchar(64) NULL DEFAULT NULL,
  `mobile` varchar(64) NULL DEFAULT NULL,
  `telephone` varchar(64) NULL DEFAULT NULL,
  `email` varchar(255) NULL DEFAULT NULL,
  `fax` varchar(64) NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `status` int NOT NULL COMMENT '状态',
  `supplier_type` int NOT NULL DEFAULT 10 COMMENT '供应商类型：10 工厂 / 20 货代 / 30 其他',
  `sort` int NULL DEFAULT NULL,
  `tax_no` varchar(64) NULL DEFAULT NULL,
  `tax_percent` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `bank_name` varchar(255) NULL DEFAULT NULL,
  `bank_account` varchar(64) NULL DEFAULT NULL,
  `bank_address` varchar(1024) NULL DEFAULT NULL,
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_supplier_product`;
CREATE TABLE `erp_supplier_product` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `supplier_id` bigint NOT NULL COMMENT '供应商编号',
  `product_id` bigint NOT NULL COMMENT '产品编号',
  `supply_price` decimal(24,6) DEFAULT NULL COMMENT '协议供货价，为空则用产品档案的采购价',
  `remark` varchar(255) DEFAULT '' COMMENT '备注',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_supplier_product` (`tenant_id`, `supplier_id`, `product_id`),
  KEY `idx_erp_supplier_product_product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP 供应商供货产品';

DROP TABLE IF EXISTS `erp_warehouse`;
CREATE TABLE `erp_warehouse` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(255) NULL DEFAULT NULL,
  `address` varchar(1024) NULL DEFAULT NULL,
  `sort` bigint NULL DEFAULT NULL,
  `remark` varchar(1024) NULL DEFAULT NULL,
  `principal` varchar(255) NULL DEFAULT NULL,
  `warehouse_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `truckage_price` decimal(24,6) NOT NULL DEFAULT 0.000000,
  `status` int NOT NULL COMMENT '状态',
  `default_status` bit(1) NOT NULL DEFAULT b'0',
  `dropship_flag` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否直发仓：外贸直运虚拟仓，货不进自有仓',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `erp_order_milestone`;
CREATE TABLE `erp_order_milestone` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `sale_order_id` bigint NOT NULL COMMENT '销售订单编号',
  `node_code` int NOT NULL COMMENT '节点：10 下单 … 90 收款',
  `plan_time` datetime NULL DEFAULT NULL COMMENT '计划时间',
  `actual_time` datetime NULL DEFAULT NULL COMMENT '实际时间',
  `remark` varchar(512) NULL DEFAULT NULL COMMENT '备注',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序，与 node_code 一致',
  `creator` varchar(64) NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_erp_order_milestone` (`tenant_id`, `sale_order_id`, `node_code`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP 直运订单跟单节点';


