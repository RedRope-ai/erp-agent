-- 智能助手菜单。可重复执行。挂在 ERP 业务根（id=597），与库存同级。
SET NAMES utf8mb4;

INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`,
                           `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
                           `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 25600, '智能助手', 'erp:agent:query', 2, 5, 597, 'agent', 'ep:chat-dot-round',
       'erp/agent/index', 'ErpAgent', 0, b'1', b'1', b'1',
       '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `id` = 25600);
