-- ============================================================
-- 转派管理功能：按钮权限（页面菜单 2007 已在初始脚本中）
-- 适用库：tienchin-video
-- ============================================================

-- 转派按钮权限，挂在“转派管理”菜单下
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (3101, '线索转派', 2007, 1, '', NULL, NULL, 1, 0, 'F', '0', '0', 'tienchin:clue:transfer', '#', 'admin', NOW(), '转派按钮权限');

-- 管理员角色授权（普通角色如也需要，可自行在角色管理里勾选）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 3101);
