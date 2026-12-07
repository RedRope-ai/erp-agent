-- P0 去 demo 痕迹。在 sql/mysql/erp-phase0-menu-scope.sql 之后执行。
-- 只改展示数据：租户名、管理员昵称、菜单可见性与图标。不改表结构。
-- 菜单只改 visible，不改 status、不删行。退货/盘点/调拨等仍保持梳底脚本的停用状态。

-- 默认租户改名，必须与前端 VITE_APP_DEFAULT_LOGIN_TENANT 一致
UPDATE `system_tenant`
SET `name` = '聚源贸易'
WHERE `name` = '芋道源码'
  AND `deleted` = b'0';

UPDATE `system_dept`
SET `name` = '聚源贸易'
WHERE `name` = '芋道源码'
  AND `deleted` = b'0';

UPDATE `system_oauth2_client`
SET `name` = '聚源进销存'
WHERE `name` = '芋道源码'
  AND `deleted` = b'0';

-- 登录后顶栏昵称、工作台问候不再显示「芋道源码」；清空远程兔子头像
UPDATE `system_users`
SET `nickname` = '管理员',
    `avatar` = ''
WHERE `id` = 1
  AND `nickname` = '芋道源码'
  AND `deleted` = b'0';

-- 隐藏开发者向菜单（只改 visible）
-- 菜单管理 6、字典管理 9、租户管理 181、OAuth 2.0 201、三方登录 529
-- 三方应用 530、三方用户 535；租户列表 129、租户套餐 182 随父级一起隐藏
UPDATE `system_menu`
SET `visible` = b'0'
WHERE `id` IN (6, 9, 129, 181, 182, 201, 529, 530, 535)
  AND `deleted` = b'0';

-- ERP / 系统管理换成业务图标（含当前停用项，避免阶段4 启用后图标仍离谱）
UPDATE `system_menu`
SET `icon` = CASE `id`
  WHEN 1 THEN 'ep:setting'
  WHEN 597 THEN 'ep:box'
  WHEN 598 THEN 'ep:goods'
  WHEN 599 THEN 'ep:goods-filled'
  WHEN 605 THEN 'ep:menu'
  WHEN 611 THEN 'ep:scale-to-original'
  WHEN 617 THEN 'ep:house'
  WHEN 618 THEN 'ep:office-building'
  WHEN 624 THEN 'ep:box'
  WHEN 627 THEN 'ep:tickets'
  WHEN 630 THEN 'ep:download'
  WHEN 644 THEN 'ep:upload'
  WHEN 636 THEN 'ep:shopping-cart'
  WHEN 637 THEN 'ep:ship'
  WHEN 651 THEN 'ep:goods'
  WHEN 652 THEN 'ep:user'
  WHEN 658 THEN 'ep:switch'
  WHEN 665 THEN 'ep:finished'
  WHEN 672 THEN 'ep:document'
  WHEN 686 THEN 'ep:sold-out'
  WHEN 693 THEN 'ep:refresh-left'
  WHEN 700 THEN 'ep:document-checked'
  WHEN 707 THEN 'ep:download'
  WHEN 714 THEN 'ep:refresh-right'
  WHEN 679 THEN 'ep:money'
  WHEN 680 THEN 'ep:wallet'
  WHEN 721 THEN 'ep:top-right'
  WHEN 728 THEN 'ep:bottom-left'
  WHEN 736 THEN 'ep:home-filled'
  ELSE `icon`
END
WHERE `id` IN (
  1, 597, 598, 599, 605, 611, 617, 618, 624, 627, 630, 644, 636, 637,
  651, 652, 658, 665, 672, 686, 693, 700, 707, 714, 679, 680, 721, 728, 736
)
  AND `deleted` = b'0';
