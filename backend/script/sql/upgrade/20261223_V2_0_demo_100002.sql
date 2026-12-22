-- 2.0 full 增量：演示租户 100002（融合教育示范校 / 套餐 3005）
-- 仅 full 脚本包含；base 不包含演示数据
insert ignore into sys_tenant values(100002, '100002', '演示管理员', '0531-00000000', '融合教育示范校', null, '演示地址（虚构）', '2.0 融合教育普通学校演示租户', null, '2.0 演示租户', 3005, '2030-12-31', -1, '0', '0', 103, 1, sysdate(), null, null);
insert ignore into focus_org_profile values(21001, '100002', '融合教育示范校', '6', '0', null, null, null, null, null, '演示管理员', null, '演示地址（虚构）', '2.0 融合教育普通学校演示租户', '1', sysdate(), '2.0 演示租户预置', '0', 103, 1, sysdate(), null, null);
insert ignore into sys_dept values(21001, '100002', 0, '0', '融合教育示范校', null, 1, null, '05310000000', null, '0', '0', 103, 1, sysdate(), null, null);
insert ignore into sys_dept values(21002, '100002', 21001, '0,21001', '资源教室', null, 1, null, '05310000000', null, '0', '0', 103, 1, sysdate(), null, null);
