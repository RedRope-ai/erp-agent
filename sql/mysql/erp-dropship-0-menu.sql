-- 外贸直运阶段 0：砍自有仓作业入口，启用收付款。
-- 不删菜单、不删表。可重复执行。
-- 导入顺序：在 erp-phase0-menu-scope / phase2 批次菜单 / hardening 之后。
SET NAMES utf8mb4;

-- 停用：自有仓作业入口（表与代码保留）
UPDATE system_menu SET status = 1
WHERE id IN (630, 644, 658, 665, 25501, 25503, 25520, 25521)
  AND deleted = b'0';

-- 退货本轮仍停用（直运退货不在 0–6 主路径）
UPDATE system_menu SET status = 1
WHERE id IN (693, 714) AND deleted = b'0';

-- 启用：收付款（直运结款必需；phase0 曾停用 721/728）
UPDATE system_menu SET status = 0
WHERE id IN (721, 728) AND deleted = b'0';
