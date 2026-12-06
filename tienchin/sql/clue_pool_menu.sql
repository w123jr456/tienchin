-- ============================================================
-- 线索公海回收功能：菜单权限 + 定时任务
-- 适用库：tienchin-video
-- 执行方式：在项目根目录 mysql 客户端执行 source sql/clue_pool_menu.sql
-- ============================================================

-- 1. 线索公海菜单（顶级菜单，路由 clue-pool，对应前端 views/tienchin/clue/pool.vue）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (3100, '线索公海', 0, 9, 'clue-pool', 'tienchin/clue/pool', NULL, 1, 0, 'C', '0', '0', 'tienchin:clue:pool', 'lock', 'admin', NOW(), '线索公海菜单');

-- 2. 定时任务记录：每天凌晨 2 点执行 clueRecycleTask.recycle()
--    job_group = SYSTEM 表示随应用启动即注册；concurrent = 1 表示禁止并发执行
INSERT INTO sys_job (job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, remark)
VALUES ('线索公海回收', 'SYSTEM', 'clueRecycleTask.recycle()', '0 0 2 * * ?', '3', '1', '0', 'admin', NOW(), '每天凌晨2点回收超期未跟进的线索到公海');
