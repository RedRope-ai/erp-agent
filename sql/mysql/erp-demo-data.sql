-- 演示主数据（tenant_id=1）。可重复执行：INSERT IGNORE，不改 id=1 的现有记录，不动业务单据。
-- 固定 id 段：单位 1001-1008、分类 1101-1105、仓库 2、供应商 2001-2006、客户 3001-3005、产品 4001-4020。
-- 分类 1101 用「粮油食品 / GRAIN」，避免与 id=1「食品饮料 FOOD」重名，也避免大米/方便面挂在饮品下。
-- 导入前先执行 sql/mysql/erp-phase2.5-product-flag.sql。
SET NAMES utf8mb4;

-- ========== 计量单位 ==========
INSERT IGNORE INTO `erp_product_unit`
  (`id`, `name`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (1001, '包', 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1002, '箱', 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1003, '台', 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1004, '个', 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1005, '套', 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1006, '卷', 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1007, '支', 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1008, '千克', 0, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 产品分类 ==========
INSERT IGNORE INTO `erp_product_category`
  (`id`, `parent_id`, `name`, `code`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (1101, 0, '粮油食品', 'GRAIN', 2, 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1102, 0, '办公用品', 'OFFICE', 3, 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1103, 0, '电子设备', 'ELEC', 4, 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1104, 0, '五金耗材', 'HARDWARE', 5, 0, '1', NOW(), '1', NOW(), b'0', 1),
  (1105, 0, '日用百货', 'DAILY', 6, 0, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 仓库 ==========
INSERT IGNORE INTO `erp_warehouse`
  (`id`, `name`, `address`, `sort`, `remark`, `principal`, `warehouse_price`, `truckage_price`,
   `status`, `default_status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (2, '深圳分仓', '深圳市宝安区福永街道物流园', 2, '', '陈志强', 0, 0, 0, b'0', '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 供应商 ==========
INSERT IGNORE INTO `erp_supplier`
  (`id`, `name`, `contact`, `mobile`, `remark`, `status`, `sort`, `tax_percent`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (2001, '广州穗丰食品有限公司', '李建国', '13800138001', '食品饮料', 0, 1, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2002, '佛山南海日化批发部', '黄美玲', '13800138002', '日用百货', 0, 2, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2003, '深圳华强电子贸易有限公司', '张伟', '13800138003', '电子设备', 0, 3, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2004, '东莞长安文具批发中心', '刘芳', '13800138004', '办公用品', 0, 4, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2005, '中山五金机电有限公司', '吴志明', '13800138005', '五金耗材', 0, 5, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (2006, '广州百佳综合百货批发中心', '郑小红', '13800138006', '日用百货、办公耗材', 0, 6, 13, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 客户 ==========
INSERT IGNORE INTO `erp_customer`
  (`id`, `name`, `contact`, `mobile`, `status`, `sort`, `tax_percent`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (3001, '天河区好邻居便利店连锁', '周敏', '13900139001', 0, 1, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (3002, '番禺区教育局采购中心', '何东', '13900139002', 0, 2, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (3003, '深圳前海智联科技有限公司', '林嘉豪', '13900139003', 0, 3, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (3004, '白云区食为先餐饮管理有限公司', '邓丽华', '13900139004', 0, 4, 13, '1', NOW(), '1', NOW(), b'0', 1),
  (3005, '佛山顺德顺客隆家电经销部', '罗文斌', '13900139005', 0, 5, 13, '1', NOW(), '1', NOW(), b'0', 1);

-- ========== 产品 ==========
INSERT IGNORE INTO `erp_product`
  (`id`, `name`, `bar_code`, `category_id`, `unit_id`, `status`, `standard`, `remark`,
   `expiry_day`, `weight`, `batch_enabled`, `serial_enabled`,
   `purchase_price`, `sale_price`, `min_price`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES
  (4001, '农夫山泉饮用天然水 550ml', 'SP002', 1, 1, 0, '550ml/瓶', '', 365, 0, b'1', b'0', 1.20, 2.00, 1.60, '1', NOW(), '1', NOW(), b'0', 1),
  (4002, '康师傅红烧牛肉面', 'SP003', 1, 1001, 0, '105g/包', '', 180, 0, b'1', b'0', 3.20, 5.00, 4.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4003, '金龙鱼食用调和油 5L', 'SP004', 1101, 1, 0, '5L/瓶', '', 540, 0, b'1', b'0', 58.00, 79.90, 69.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4004, '五常大米 10kg', 'SP005', 1101, 1001, 0, '10kg/包', '', 365, 0, b'1', b'0', 55.00, 79.00, 65.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4005, '蒙牛纯牛奶 250ml×24', 'SP006', 1, 1002, 0, '24盒/箱', '', 180, 0, b'1', b'0', 42.00, 58.00, 48.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4006, 'A4 复印纸 70g 500张', 'SP007', 1102, 1001, 0, '500张/包', '', NULL, 0, b'0', b'0', 18.00, 26.00, 21.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4007, '晨光中性笔 0.5mm', 'SP008', 1102, 1007, 0, '0.5mm/支', '', NULL, 0, b'0', b'0', 0.80, 2.00, 1.20, '1', NOW(), '1', NOW(), b'0', 1),
  (4008, '得力订书机 12号', 'SP009', 1102, 1004, 0, '12号/个', '', NULL, 0, b'0', b'0', 12.00, 22.00, 16.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4009, 'A4 塑料文件夹', 'SP010', 1102, 1004, 0, '蓝色/个', '', NULL, 0, b'0', b'0', 3.00, 6.00, 4.50, '1', NOW(), '1', NOW(), b'0', 1),
  (4010, '联想 ThinkPad E14 笔记本', 'SP011', 1103, 1003, 0, 'i5/16G/512G', '', NULL, 0, b'1', b'1', 4200.00, 5299.00, 4800.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4011, '惠普 LaserJet M404dn 打印机', 'SP012', 1103, 1003, 0, 'A4黑白激光', '', NULL, 0, b'1', b'1', 980.00, 1399.00, 1150.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4012, '戴尔 U2723QE 显示器 27寸', 'SP013', 1103, 1003, 0, '27寸 4K', '', NULL, 0, b'1', b'1', 2100.00, 2899.00, 2500.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4013, '小米 AX3000 路由器', 'SP014', 1103, 1003, 0, 'WiFi6', '', NULL, 0, b'1', b'1', 180.00, 269.00, 220.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4014, '304 不锈钢内六角螺丝 M6', 'SP015', 1104, 1001, 0, 'M6×20 100颗/包', '', NULL, 0, b'0', b'0', 8.00, 15.00, 11.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4015, '国标铜芯电线 2.5平方', 'SP016', 1104, 1006, 0, '2.5mm² 100m/卷', '', NULL, 0, b'0', b'0', 165.00, 228.00, 190.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4016, 'LED 球泡灯 9W 白光', 'SP017', 1104, 1004, 0, 'E27/9W', '', NULL, 0, b'0', b'0', 4.50, 9.90, 6.50, '1', NOW(), '1', NOW(), b'0', 1),
  (4017, '威露士洗手液 500ml', 'SP018', 1105, 1, 0, '500ml/瓶', '', 730, 0, b'1', b'0', 9.80, 16.90, 12.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4018, '维达抽纸 3层 130抽', 'SP019', 1105, 1001, 0, '3层/130抽', '', 1095, 0, b'0', b'0', 3.20, 5.90, 4.50, '1', NOW(), '1', NOW(), b'0', 1),
  (4019, '妙洁一次性手套 100只', 'SP020', 1105, 1001, 0, '100只/包', '', NULL, 0, b'0', b'0', 6.50, 12.00, 9.00, '1', NOW(), '1', NOW(), b'0', 1),
  (4020, '立白洗衣液 3kg', 'SP021', 1105, 1, 0, '3kg/瓶', '', 1095, 0, b'1', b'0', 22.00, 35.90, 28.00, '1', NOW(), '1', NOW(), b'0', 1);

-- INSERT IGNORE 不会更新已有行，重跑脚本时把分类名、2006 供应商名改到位
UPDATE `erp_product_category` SET `name` = '粮油食品', `code` = 'GRAIN' WHERE `id` = 1101 AND `tenant_id` = 1;
UPDATE `erp_supplier` SET `name` = '广州百佳综合百货批发中心', `remark` = '日用百货、办公耗材' WHERE `id` = 2006 AND `tenant_id` = 1;

-- 水、牛奶、方便面属于食品饮料，粮油只留大米和食用油
UPDATE `erp_product` SET `category_id` = 1
WHERE `id` IN (4001, 4002, 4005) AND `tenant_id` = 1;

-- 分类排序撞了，1101 挪到 2，其余顺延
UPDATE `erp_product_category` SET `sort` = 2 WHERE `id` = 1101 AND `tenant_id` = 1;
UPDATE `erp_product_category` SET `sort` = 3 WHERE `id` = 1102 AND `tenant_id` = 1;
UPDATE `erp_product_category` SET `sort` = 4 WHERE `id` = 1103 AND `tenant_id` = 1;
UPDATE `erp_product_category` SET `sort` = 5 WHERE `id` = 1104 AND `tenant_id` = 1;
UPDATE `erp_product_category` SET `sort` = 6 WHERE `id` = 1105 AND `tenant_id` = 1;
