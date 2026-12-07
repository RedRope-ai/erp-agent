-- Phase 2 收尾：批次库存、序列号列表菜单与查询权限、序列号状态字典。
-- 在 sql/mysql/erp-phase2-batch-serial.sql 之后执行。
-- 超级管理员登录后即可看到「库存 → 批次库存 / 序列号」。
SET NAMES utf8mb4;

-- 库存(617) 下新增两个列表页。ID 从 25501 起，避开上游 ruoyi-vue-pro.sql 已占用编号。
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25501, '批次库存', '', 2, 7, 617, 'batch', 'ep:collection-tag',
       'erp/stock/batch/index', 'ErpStockBatch', 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25501);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25502, '批次库存查询', 'erp:stock-batch:query', 3, 1, 25501, '', '',
       '', NULL, 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25502);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25503, '序列号', '', 2, 8, 617, 'serial', 'ep:key',
       'erp/stock/serial/index', 'ErpSerialNumber', 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25503);

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25504, '序列号查询', 'erp:serial-number:query', 3, 1, 25503, '', '',
       '', NULL, 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25504);

INSERT INTO `system_dict_type` (`id`, `name`, `type`, `status`, `remark`, `creator`, `create_time`,
                                `updater`, `update_time`, `deleted`, `deleted_time`)
SELECT 663, 'ERP 序列号状态', 'erp_serial_status', 0, 'ErpSerialStatusEnum：10 在库 / 20 预占 / 30 已售 / 40 已退',
       '1', NOW(), '1', NOW(), b'0', '1970-01-01 00:00:00'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_type` WHERE `id` = 663 OR `type` = 'erp_serial_status');

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3192, 10, '在库', '10', 'erp_serial_status', 0, 'success', '', '',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3192);

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3193, 20, '预占', '20', 'erp_serial_status', 0, 'warning', '', '阶段2 订单预占仍按数量，此状态预留',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3193);

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3194, 30, '已售', '30', 'erp_serial_status', 0, 'info', '', '',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3194);

INSERT INTO `system_dict_data` (`id`, `sort`, `label`, `value`, `dict_type`, `status`, `color_type`,
                                `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3195, 40, '已退', '40', 'erp_serial_status', 0, 'danger', '', '',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `id` = 3195);
