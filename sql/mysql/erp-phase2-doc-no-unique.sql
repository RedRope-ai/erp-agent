-- Phase 2 收尾：单据号唯一约束，避免 Redis 序号回绕后写入重复单号。
-- 在 sql/mysql/erp-phase2-batch-serial-menu.sql 之后执行。
-- 唯一索引含 tenant_id、deleted，与多租户软删规则一致。
SET NAMES utf8mb4;

ALTER TABLE `erp_purchase_in`
  ADD UNIQUE KEY `uk_erp_purchase_in_no` (`tenant_id`, `no`, `deleted`);

ALTER TABLE `erp_purchase_order`
  ADD UNIQUE KEY `uk_erp_purchase_order_no` (`tenant_id`, `no`, `deleted`);

ALTER TABLE `erp_sale_out`
  ADD UNIQUE KEY `uk_erp_sale_out_no` (`tenant_id`, `no`, `deleted`);

ALTER TABLE `erp_sale_order`
  ADD UNIQUE KEY `uk_erp_sale_order_no` (`tenant_id`, `no`, `deleted`);
