-- 供应商供货范围（多对多）。保存时物理删除后重插，唯一索引不含 deleted。
-- 导入顺序：在 erp-demo-data.sql 之后执行本脚本和 erp-supplier-product-data.sql。
-- 可重复执行：表已存在则跳过。
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `erp_supplier_product` (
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
