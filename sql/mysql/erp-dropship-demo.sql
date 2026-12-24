-- 外贸直运演示主数据（tenant_id=1）。可重复执行：INSERT IGNORE / NOT EXISTS，不改 erp-demo-data.sql 已有 id 段。
-- 固定 id 段：分类 1301–1305、供应商工厂 2201–2205、货代 2211–2213、客户 3201–3205、产品 4201–4210、仓库 101、单位 1009。
-- 前置：sql/mysql/erp-dropship-0-master.sql
SET NAMES utf8mb4;

-- ========== 计量单位：件 ==========
INSERT IGNORE INTO `erp_product_unit`
  (`id`, `name`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (1009, '件', 0, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 产品分类 ==========
INSERT IGNORE INTO `erp_product_category`
  (`id`, `parent_id`, `name`, `code`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (1301, 0, '厨具餐厨', 'KITCHEN', 11, 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1302, 0, '家居收纳', 'STORAGE', 12, 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1303, 0, '户外休闲', 'OUTDOOR', 13, 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1304, 0, '餐厨消耗', 'CONSUMABLE', 14, 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1305, 0, '礼品赠品', 'GIFT', 15, 0, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 直发仓（全租户仅一条；不设为默认仓）==========
INSERT INTO `erp_warehouse`
  (`id`, `name`, `address`, `sort`, `remark`, `principal`, `warehouse_price`, `truckage_price`,
   `status`, `default_status`, `dropship_flag`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT 101, '直发仓', '工厂直发 / 指定港口，货不进自有仓', 99, '外贸直运虚拟仓，仅用于直发过账，净结存应为 0',
       '', 0, 0, 0, b'0', b'1', '1', NOW(), '1', NOW(), b'0', 1
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `erp_warehouse`
  WHERE `tenant_id` = 1 AND `deleted` = b'0'
    AND (`id` = 101 OR `dropship_flag` = b'1' OR `name` = '直发仓')
);

UPDATE `erp_warehouse`
SET `dropship_flag` = b'1',
    `default_status` = b'0',
    `name` = '直发仓',
    `remark` = '外贸直运虚拟仓，仅用于直发过账，净结存应为 0'
WHERE `tenant_id` = 1 AND `deleted` = b'0'
  AND (`id` = 101 OR `name` = '直发仓');

-- ========== 工厂（supplier_type=10）==========
INSERT IGNORE INTO `erp_supplier`
  (`id`, `name`, `contact`, `mobile`, `remark`, `status`, `supplier_type`, `sort`, `tax_percent`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (2201, '佛山南海厨具厂', '陈工', '13810138001', '竹砧板、硅胶餐具', 0, 10, 21, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2202, '义乌日用塑料厂', '王丽', '13810138002', '收纳箱、真空袋', 0, 10, 22, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2203, '宁波慈溪家居厂', '周强', '13810138003', '沥水篮、托盘', 0, 10, 23, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2204, '台州户外用品厂', '林涛', '13810138004', '野餐垫、折叠椅', 0, 10, 24, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2205, '揭阳不锈钢餐具厂', '黄师傅', '13810138005', '锅铲、烧烤架', 0, 10, 25, 13, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 货代（supplier_type=20）==========
INSERT IGNORE INTO `erp_supplier`
  (`id`, `name`, `contact`, `mobile`, `remark`, `status`, `supplier_type`, `sort`, `tax_percent`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (2211, '深圳海通货代', '刘洋', '13820138011', '深圳港 FOB / CIF 汉堡', 0, 20, 31, 6, '1', NOW(), '1', NOW(), b'0', 1),
  (2212, '宁波港联货代', '赵敏', '13820138012', '宁波港 东南亚线', 0, 20, 32, 6, '1', NOW(), '1', NOW(), b'0', 1),
  (2213, '青岛远洋货代', '孙磊', '13820138013', '青岛港 日韩线', 0, 20, 33, 6, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 海外客户 ==========
INSERT IGNORE INTO `erp_customer`
  (`id`, `name`, `contact`, `mobile`, `email`, `status`, `sort`, `tax_percent`, `country`, `currency`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (3201, 'Mueller Home GmbH', 'Anna Mueller', '', 'anna@mueller-home.de', 0, 21, 0, '德国', 'EUR', '1', NOW(), '1', NOW(), b'0', 1),
  (3202, 'Tokyo Living Co.', 'Sato Kenji', '', 'sato@tokyoliving.co.jp', 0, 22, 0, '日本', 'JPY', '1', NOW(), '1', NOW(), b'0', 1),
  (3203, 'Nordik Kitchen AB', 'Erik Holm', '', 'erik@nordik.se', 0, 23, 0, '瑞典', 'EUR', '1', NOW(), '1', NOW(), b'0', 1),
  (3204, 'Maple Home Inc.', 'Sarah Chen', '', 'sarah@maplehome.ca', 0, 24, 0, '加拿大', 'USD', '1', NOW(), '1', NOW(), b'0', 1),
  (3205, 'Seoul Living Co.', 'Kim Minjun', '', 'kim@seoulliving.kr', 0, 25, 0, '韩国', 'USD', '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 外贸产品（采购价/销售价为人民币参考，报价阶段再按汇率核算）==========
INSERT IGNORE INTO `erp_product`
  (`id`, `name`, `bar_code`, `category_id`, `unit_id`, `status`, `standard`, `remark`,
   `expiry_day`, `weight`, `batch_enabled`, `serial_enabled`,
   `purchase_price`, `sale_price`, `min_price`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (4201, '竹纤维砧板', 'DS001', 1301, 1009, 0, '30×40cm', '贯穿演示：Mueller 询价 500 件', NULL, 0.80, b'0', b'0', 18.00, 35.00, 28.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4202, '硅胶餐具套装', 'DS002', 1301, 1005, 0, '6件套', '', NULL, 0.35, b'0', b'0', 12.50, 24.00, 19.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4203, '不锈钢锅铲套装', 'DS003', 1301, 1005, 0, '4件套', '', NULL, 0.60, b'0', b'0', 15.00, 29.00, 23.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4204, '折叠收纳箱', 'DS004', 1302, 1009, 0, '45L', '', NULL, 1.20, b'0', b'0', 22.00, 42.00, 34.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4205, '真空压缩袋', 'DS005', 1302, 1005, 0, '中号 6 只', '', NULL, 0.45, b'0', b'0', 8.00, 16.00, 12.50, '1', NOW(), '1', NOW(), b'0', 1),
  (4206, '野餐垫', 'DS006', 1303, 1009, 0, '200×150cm', '', NULL, 0.90, b'0', b'0', 19.00, 36.00, 28.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4207, '便携烧烤架', 'DS007', 1303, 1009, 0, '折叠式', '', NULL, 3.50, b'0', b'0', 68.00, 128.00, 99.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4208, '竹制托盘', 'DS008', 1301, 1009, 0, '40×25cm', '', NULL, 0.55, b'0', b'0', 14.00, 27.00, 21.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4209, '硅胶沥水篮', 'DS009', 1301, 1009, 0, '可折叠', '', NULL, 0.28, b'0', b'0', 9.50, 18.00, 14.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4210, '户外折叠椅', 'DS010', 1303, 1009, 0, '承重 120kg', '', NULL, 2.10, b'0', b'0', 45.00, 89.00, 72.00, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 直运工厂供货关系（产品 → 工厂，未维护则直运下拉为空）==========
INSERT IGNORE INTO `erp_supplier_product`
  (`supplier_id`, `product_id`, `supply_price`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  -- 2201 佛山南海厨具厂
  (2201, 4201, 18.00, '', '1', NOW(), '1', NOW(), b'0', 1),
  (2201, 4202, 12.50, '', '1', NOW(), '1', NOW(), b'0', 1),
  (2201, 4208, 14.00, '', '1', NOW(), '1', NOW(), b'0', 1),
  -- 2202 义乌日用塑料厂
  (2202, 4204, 22.00, '', '1', NOW(), '1', NOW(), b'0', 1),
  (2202, 4205, 8.00,  '', '1', NOW(), '1', NOW(), b'0', 1),
  -- 2203 宁波慈溪家居厂：沥水篮、托盘（与厨具厂重叠比价）
  (2203, 4208, 13.50, '', '1', NOW(), '1', NOW(), b'0', 1),
  (2203, 4209, 9.50,  '', '1', NOW(), '1', NOW(), b'0', 1),
  (2201, 4209, 9.20,  '', '1', NOW(), '1', NOW(), b'0', 1),
  -- 2204 台州户外用品厂
  (2204, 4206, 19.00, '', '1', NOW(), '1', NOW(), b'0', 1),
  (2204, 4210, 45.00, '', '1', NOW(), '1', NOW(), b'0', 1),
  -- 2205 揭阳不锈钢餐具厂
  (2205, 4203, 15.00, '', '1', NOW(), '1', NOW(), b'0', 1),
  (2205, 4207, 68.00, '', '1', NOW(), '1', NOW(), b'0', 1);
