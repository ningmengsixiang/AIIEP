-- T35/T36 筛查分析与视频生命周期：记录分析任务号与视频预检指标
ALTER TABLE focus_screen_record
  ADD COLUMN analysis_task_id varchar(64) DEFAULT NULL COMMENT '分析适配器任务ID' AFTER data_source,
  ADD COLUMN video_quality_json json DEFAULT NULL COMMENT '视频预检指标（时长/光线/人脸/遮挡/清晰度）' AFTER analysis_task_id;

-- T37 筛查线索菜单（20101 / 20102）与按钮（20200-20206）授权给租户管理员
-- 筛查记录详情查询按钮
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, remark)
SELECT 20103, '筛查记录-查看', 20101, 8, '', NULL, '', 1, 0, 'F', '0', '0', 'focus:screenRecord:query', '#', 103, 1, now(), ''
  FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 20103);

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
  FROM sys_role r
  JOIN sys_menu m ON m.menu_id IN (20100, 20101, 20102, 20103, 20200, 20201, 20202, 20203, 20204, 20205, 20206)
 WHERE r.role_key = 'admin'
   AND NOT EXISTS (
       SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
   );
