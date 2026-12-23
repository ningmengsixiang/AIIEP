-- 2.0 T42-T54 增量表与字段（幂等）
CREATE TABLE IF NOT EXISTS focus_inclusive_student (
  id BIGINT PRIMARY KEY, tenant_id VARCHAR(20) NOT NULL, school_tenant_id VARCHAR(20) NOT NULL,
  teacher_id BIGINT NOT NULL, child_id BIGINT NOT NULL, class_name VARCHAR(80),
  status CHAR(1) DEFAULT '0', del_flag CHAR(1) DEFAULT '0',
  create_dept BIGINT, create_by BIGINT, create_time DATETIME, update_by BIGINT, update_time DATETIME,
  UNIQUE KEY uk_school_teacher_child (school_tenant_id, teacher_id, child_id)
) COMMENT='融合教育负责学生关系（DS25 InclusiveScope）';
CREATE TABLE IF NOT EXISTS focus_toolkit_template (
  id BIGINT PRIMARY KEY, tenant_id VARCHAR(20) NOT NULL, kit_no VARCHAR(40), title VARCHAR(200),
  category VARCHAR(80), scene_desc VARCHAR(500), items_json LONGTEXT, is_system CHAR(1) DEFAULT '0',
  status CHAR(1) DEFAULT '0', del_flag CHAR(1) DEFAULT '0',
  create_dept BIGINT, create_by BIGINT, create_time DATETIME, update_by BIGINT, update_time DATETIME
) COMMENT='课堂支持工具包模板（F18.5）';
CREATE TABLE IF NOT EXISTS focus_region_metric_daily (
  id BIGINT PRIMARY KEY, stat_date DATE NOT NULL, region_code VARCHAR(40) NOT NULL, region_name VARCHAR(100),
  screen_count INT DEFAULT 0, report_count INT DEFAULT 0, referral_count INT DEFAULT 0, accepted_count INT DEFAULT 0,
  closed_count INT DEFAULT 0, avg_response_hours DECIMAL(10,2) DEFAULT 0, resource_count INT DEFAULT 0,
  collab_count INT DEFAULT 0, close_reason_json TEXT, create_time DATETIME,
  UNIQUE KEY uk_region_day (stat_date, region_code)
) COMMENT='区域指标日汇总';
ALTER TABLE focus_assist_exam ADD COLUMN report_file_id BIGINT NULL COMMENT '脑电报告私有文件ID' AFTER eeg_json;
ALTER TABLE focus_assist_exam ADD COLUMN behavior_summary_json LONGTEXT NULL COMMENT '双人标注汇总' AFTER kappa;
