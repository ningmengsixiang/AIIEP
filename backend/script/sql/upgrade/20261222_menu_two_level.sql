-- 2026-12-22 菜单拍平为两级：工作台作为一级菜单置顶；康教业务为一级大菜单，所有业务页面直接挂在 20000 下。
-- 适用于已在运行的库；新库由 base/full SQL 直接初始化。

UPDATE sys_menu SET parent_id = 0, path = '/focus/workbench', component = 'focus/workbench/index', order_num = 1 WHERE menu_id = 20001;
UPDATE sys_menu SET order_num = 2 WHERE menu_id = 20000;
UPDATE sys_menu SET parent_id = 20000, path = 'org', order_num = 999 WHERE menu_id = 20002;
UPDATE sys_menu SET parent_id = 20000, path = 'child/index', order_num = 10 WHERE menu_id = 20011;
UPDATE sys_menu SET parent_id = 20000, path = 'child/detail', order_num = 910 WHERE menu_id = 20012;
UPDATE sys_menu SET parent_id = 20000, path = 'child/consent', order_num = 20 WHERE menu_id = 20013;
UPDATE sys_menu SET parent_id = 20000, path = 'child/referral', order_num = 30 WHERE menu_id = 20014;
UPDATE sys_menu SET parent_id = 20000, path = 'child/grant', order_num = 40 WHERE menu_id = 20015;
UPDATE sys_menu SET parent_id = 20000, path = 'assessment/index', order_num = 110 WHERE menu_id = 20021;
UPDATE sys_menu SET parent_id = 20000, path = 'assessment/detail', order_num = 920 WHERE menu_id = 20022;
UPDATE sys_menu SET parent_id = 20000, path = 'assessment/compare', order_num = 921 WHERE menu_id = 20023;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/index', order_num = 210 WHERE menu_id = 20031;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/edit', order_num = 930 WHERE menu_id = 20032;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/detail', order_num = 931 WHERE menu_id = 20033;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/review', order_num = 220 WHERE menu_id = 20034;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/meeting', order_num = 230 WHERE menu_id = 20035;
UPDATE sys_menu SET parent_id = 20000, path = 'train/plan', order_num = 310 WHERE menu_id = 20041;
UPDATE sys_menu SET parent_id = 20000, path = 'train/schedule', order_num = 320 WHERE menu_id = 20042;
UPDATE sys_menu SET parent_id = 20000, path = 'train/session', order_num = 330 WHERE menu_id = 20043;
UPDATE sys_menu SET parent_id = 20000, path = 'train/observation', order_num = 340 WHERE menu_id = 20044;
UPDATE sys_menu SET parent_id = 20000, path = 'report/index', order_num = 410 WHERE menu_id = 20051;
UPDATE sys_menu SET parent_id = 20000, path = 'report/detail', order_num = 940 WHERE menu_id = 20052;
UPDATE sys_menu SET parent_id = 20000, path = 'rescue/record', order_num = 510 WHERE menu_id = 20061;
UPDATE sys_menu SET parent_id = 20000, path = 'rescue/serviceLog', order_num = 520 WHERE menu_id = 20062;
UPDATE sys_menu SET parent_id = 20000, path = 'rescue/settlement', order_num = 530 WHERE menu_id = 20063;
UPDATE sys_menu SET parent_id = 20000, path = 'dashboard/org', order_num = 610 WHERE menu_id = 20071;
UPDATE sys_menu SET parent_id = 20000, path = 'dashboard/workload', order_num = 620 WHERE menu_id = 20072;
UPDATE sys_menu SET parent_id = 20000, path = 'config/dimension', order_num = 710 WHERE menu_id = 20081;
UPDATE sys_menu SET parent_id = 20000, path = 'config/threshold', order_num = 720 WHERE menu_id = 20082;
UPDATE sys_menu SET parent_id = 20000, path = 'config/level', order_num = 730 WHERE menu_id = 20083;
UPDATE sys_menu SET parent_id = 20000, path = 'config/goalLibrary', order_num = 740 WHERE menu_id = 20084;
UPDATE sys_menu SET parent_id = 20000, path = 'config/template', order_num = 750 WHERE menu_id = 20085;
UPDATE sys_menu SET parent_id = 20000, path = 'audit/index', order_num = 810 WHERE menu_id = 20091;
UPDATE sys_menu SET parent_id = 20000, path = 'audit/ai', order_num = 820 WHERE menu_id = 20092;
UPDATE sys_menu SET parent_id = 20000, path = 'audit/aiLog', order_num = 830 WHERE menu_id = 20093;

-- 删除原分组菜单节点及其角色授权引用，并同步清理套餐菜单清单中的分组编号。
DELETE FROM sys_role_menu WHERE menu_id IN (20010,20020,20030,20040,20050,20060,20070,20080,20090);
DELETE FROM sys_menu WHERE menu_id IN (20010,20020,20030,20040,20050,20060,20070,20080,20090);
UPDATE sys_tenant_package SET menu_ids = REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(menu_ids, ',20010', ''), ',20020', ''), ',20030', ''), ',20040', ''), ',20050', ''), ',20060', ''), ',20070', ''), ',20080', ''), ',20090', '');
