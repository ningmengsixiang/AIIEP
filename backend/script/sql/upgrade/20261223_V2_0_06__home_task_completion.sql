-- T32：PRD F17.2 要求家庭任务打卡记录提交完成度（完成 / 部分 / 未完成），
-- SDD 表字段清单遗漏该列，补充于 focus_home_task_checkin。
ALTER TABLE focus_home_task_checkin
  ADD COLUMN completion char(1) NOT NULL DEFAULT '1' COMMENT '完成度（1完成 2部分 3未完成）' AFTER late_flag;

-- T32：为已存在租户的管理员角色补齐家庭任务菜单（20130 目录 / 20131 列表 / 20132 详情 / 20238-20242 按钮）
insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
from sys_role r
join (select 20130 as menu_id union all select 20131 union all select 20132 union all select 20238
      union all select 20239 union all select 20240 union all select 20241 union all select 20242) m
where r.role_key = 'admin' and r.del_flag = '0';

-- T32：focus_home_task_comment 补齐 MyBatis-Plus 公共审计列（update_by / update_time），与其余三表一致
ALTER TABLE focus_home_task_comment
  ADD COLUMN update_by bigint NULL COMMENT '更新者' AFTER create_time,
  ADD COLUMN update_time datetime NULL COMMENT '更新时间' AFTER update_by;
