-- 2.0 新增 37 张表（10 张核心表按 SDD 3.3 原文 + 27 张按 SDD 3.4 字段清单落地）
-- 1 早期筛查记录
create table if not exists focus_screen_record (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  screen_no varchar(24) not null comment '筛查编号（SCR-YYYYMMDD-0001）',
  child_id bigint default null comment '儿童ID（筛查先于建档，可空）',
  temp_child_name_enc varchar(200) default null comment '临时儿童姓名（加密）',
  temp_guardian_phone_enc varchar(255) default null comment '临时监护人手机号（加密）',
  temp_guardian_phone_hash varchar(64) default null comment '临时手机号哈希（匹配用）',
  birth_date date default null comment '出生日期',
  guardian_user_id bigint not null comment '家长账号ID（focus_family_guardian.id）',
  consent_id bigint not null comment '筛查视频单独同意ID',
  guardian_consent_snapshot_json json default null comment '同意快照（模板版本、签署时间、范围位）',
  status char(1) not null default '0' comment '状态（0待分析 1分析中 2已完成 3分析失败 4已作废）',
  upload_duration_sec int not null default 0 comment '上传视频时长（秒）',
  model_version_id bigint default null comment '筛查模型版本ID',
  result_level char(1) default null comment '提示档位（1建议关注 2建议进一步了解 3建议寻求专业评估）',
  dim_scores_json json default null comment '维度得分（仅维度码与分数，不含病名）',
  clips_json json default null comment '关键片段（时间区间+标签+描述，不含路径）',
  next_steps varchar(1000) default null comment '下一步建议（经 DS16 无诊断词校验）',
  analysis_started_at datetime default null comment '分析开始时间',
  analysis_finished_at datetime default null comment '分析完成时间',
  fail_reason varchar(500) default null comment '失败原因',
  retry_count tinyint not null default 0 comment '重试次数',
  video_deleted_at datetime default null comment '视频删除时间',
  video_delete_reason char(1) default null comment '视频删除原因（1分析完成 2家长手动 3到期 4撤回同意 5作废）',
  data_source char(1) not null default '1' comment '来源（focus_data_source_2，1筛查）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_screen_no (tenant_id, screen_no),
  key idx_screen_guardian (guardian_user_id, create_time),
  key idx_screen_child (child_id),
  key idx_screen_status (tenant_id, status, create_time)
) engine=innodb comment='早期筛查记录';

-- 2 筛查视频存储任务
create table if not exists focus_screen_video_job (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  job_id varchar(64) not null comment '任务ID（UUID）',
  screen_id bigint not null comment '筛查记录ID',
  bucket varchar(100) not null comment '对象存储桶（私有）',
  object_key_enc varchar(500) not null comment '对象键（加密，列表不返回）',
  file_size bigint not null default 0 comment '文件大小（字节）',
  duration_sec int not null default 0 comment '视频时长（秒）',
  upload_status char(1) not null default '0' comment '上传状态（0待上传 1已上传）',
  store_status char(1) not null default '1' comment '存储状态（1已存 2已删除 3待删除）',
  retention_days_snapshot tinyint not null default 0 comment '留存天数快照（0–7）',
  expire_at datetime default null comment '到期时间（0 表示分析完成后立即）',
  delete_reason char(1) default null comment '删除原因（1分析完成 2家长手动 3到期 4撤回同意 5作废）',
  deleted_at datetime default null comment '删除时间',
  delete_audit_id bigint default null comment '删除审计ID',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_video_job (job_id),
  key idx_video_screen (screen_id),
  key idx_video_purge (store_status, expire_at)
) engine=innodb comment='筛查视频存储任务';

-- 3 辅助检查单
create table if not exists focus_assist_exam (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  exam_no varchar(24) not null comment '辅助检查编号（AE-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  assessment_id bigint not null comment '关联评估ID',
  exam_type char(1) not null comment '类型（1眼动 2脑电 3行为标注 4其他）',
  initiator_id bigint not null comment '发起人ID',
  exam_date date not null comment '检查日期',
  device_id bigint default null comment '设备ID（可空）',
  consent_id bigint not null comment '辅助检查单独同意ID',
  status char(1) not null default '0' comment '状态（0待采集 1采集中 2待解读 3已确认 4已作废）',
  quality_flag char(1) not null default '0' comment '质控标记（0正常 1需重采 2待补录 3需复核）',
  quality_note varchar(500) default null comment '质控说明',
  quality_resolved_flag char(1) not null default '0' comment '质控是否已处置（0否 1是）',
  eye_metrics_json json default null comment '眼动指标（fix_latency/stability/target_ratio/revisit/calibration_passed/sample_sec）',
  eeg_json json default null comment '脑电结构化字段（device_org/report_date/bands/indicators/report_file_id）',
  annotation_file_id bigint default null comment '行为标注视频文件ID',
  kappa decimal(4,2) default null comment '双人标注一致性κ',
  doctor_opinion varchar(4000) default null comment '医师综合意见（AI 草稿不得写入）',
  review_conclusion char(1) default null comment '复核结论（1认可 2部分认可 3不认可）',
  doctor_id bigint default null comment '确认医师ID',
  sign_json json default null comment '电子签名（签名值、时间、证书指纹）',
  ai_draft_json json default null comment 'AI 草稿（只读展示，带 AI 标识）',
  ai_draft_flag char(1) not null default '0' comment '是否 AI 草稿（0否 1是）',
  confirmed_at datetime default null comment '医师确认时间',
  data_source char(1) not null default '4' comment '来源（focus_data_source_2，4辅助检查/10模拟数据）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_exam_no (tenant_id, exam_no),
  key idx_exam_assess (assessment_id, exam_type, status),
  key idx_exam_child (child_id, exam_date)
) engine=innodb comment='辅助检查单';

-- 4 数字疗法处方
create table if not exists focus_dtx_prescription (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  rx_no varchar(24) not null comment '处方编号（RX-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  iep_plan_id bigint not null comment '个别化计划ID',
  iep_version int not null comment 'IEP 版本号',
  goal_ids_json json not null comment '短期目标ID数组（≥1）',
  frequency_per_week tinyint not null default 3 comment '每周次数',
  duration_limit_min smallint not null default 15 comment '单次时长上限（分钟，≤30）',
  cycle_start date not null comment '周期开始',
  cycle_end date not null comment '周期结束',
  status char(1) not null default '0' comment '状态（0草稿 1执行中 2已完成 3已停用）',
  prescriber_id bigint not null comment '开方人ID',
  stop_reason varchar(500) default null comment '停用原因',
  ai_suggest_flag char(1) not null default '0' comment '是否 AI 建议草稿',
  data_source char(1) not null default '5' comment '来源（focus_data_source_2，5数字疗法）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_rx_no (tenant_id, rx_no),
  key idx_rx_child (child_id, status),
  key idx_rx_plan (iep_plan_id, status)
) engine=innodb comment='数字疗法处方';

-- 5 数字疗法场次
create table if not exists focus_dtx_session (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  session_id varchar(64) not null comment '端侧会话ID（幂等键，租户内唯一）',
  rx_id bigint not null comment '处方ID',
  child_id bigint not null comment '儿童ID',
  scene_id bigint not null comment '场景ID',
  scene_version varchar(20) not null comment '场景版本快照',
  started_at datetime not null comment '开始时间',
  ended_at datetime default null comment '结束时间',
  duration_sec int not null default 0 comment '时长（秒，服务端按上限截断）',
  duration_limit_snapshot int not null comment '单次上限快照（秒）',
  completion_rate decimal(5,2) default null comment '完成度（%）',
  interaction_rounds int not null default 0 comment '互动轮次',
  target_hits_json json default null comment '目标行为命中（目标码、次数、时间点）',
  avg_reaction_ms int default null comment '平均反应时（毫秒）',
  initiative_count int not null default 0 comment '主动发起次数',
  end_reason char(1) default null comment '结束原因（1正常完成 2达到时长上限 3一键中止 4安全词 5异常中断）',
  safety_confirm_json json default null comment '开始前确认（成人陪同、晕动提示）',
  device_mode char(1) not null default '1' comment '设备模式（1桌面 2PICO WebXR 3平板）',
  sync_status char(1) not null default '1' comment '同步状态（1已同步）',
  data_source char(1) not null default '5' comment '来源（focus_data_source_2，5数字疗法/10模拟）',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_session_id (tenant_id, session_id),
  key idx_session_rx (rx_id),
  key idx_session_child (child_id, started_at)
) engine=innodb comment='数字疗法场次';

-- 6 家庭训练任务
create table if not exists focus_home_task (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  task_no varchar(24) not null comment '任务编号（HT-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  iep_plan_id bigint default null comment '个别化计划ID（学校简版任务可空）',
  goal_id bigint default null comment '短期目标ID（学校简版任务可空）',
  issuer_id bigint not null comment '下发人ID',
  source_type char(1) not null default '1' comment '来源（1治疗师/医师 2学校教师简版）',
  title varchar(200) not null comment '任务名称',
  description varchar(2000) default null comment '任务说明',
  media_ids_json json default null comment '示范图文/短视频文件ID数组',
  frequency varchar(100) default null comment '建议频次描述',
  suggest_duration_min smallint default null comment '建议时长（分钟）',
  due_date date default null comment '截止日期',
  checkin_require varchar(500) default null comment '打卡要求',
  status char(1) not null default '0' comment '状态（0待打卡 1待点评 2已点评 3已过期 4已关闭）',
  batch_id varchar(64) default null comment '批量下发批次号',
  template_id bigint default null comment '来源模板ID',
  data_source char(1) not null default '6' comment '来源（focus_data_source_2，6家庭）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_task_no (tenant_id, task_no),
  key idx_task_child (child_id, status),
  key idx_task_goal (goal_id, status),
  key idx_task_batch (batch_id)
) engine=innodb comment='家庭训练任务';

-- 7 课堂快评
create table if not exists focus_classroom_observation (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（学校租户）',
  obs_no varchar(24) not null comment '快评编号（CO-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  school_tenant_id varchar(20) not null comment '学校租户编号',
  observer_id bigint not null comment '观察教师ID',
  scene char(1) not null comment '场景（1课堂 2课间 3活动）',
  score_attention tinyint not null comment '注意力（1–5）',
  score_emotion tinyint not null comment '情绪（1–5）',
  score_peer tinyint not null comment '同伴交往（1–5）',
  score_task tinyint not null comment '任务完成（1–5）',
  score_rule tinyint not null comment '规则遵循（1–5）',
  note varchar(1000) default null comment '备注',
  observed_at datetime not null comment '观察时间',
  mode char(1) not null default '1' comment '模式（1在线 2离线暂存）',
  status char(1) not null default '0' comment '状态（0草稿 1已提交 2已复核）',
  sync_key varchar(64) not null comment '端侧幂等键',
  submitted_at datetime default null comment '提交时间',
  reviewer_id bigint default null comment '复核人ID',
  review_comment varchar(500) default null comment '复核意见',
  data_source char(1) not null default '7' comment '来源（focus_data_source_2，7学校）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_classroom_sync (tenant_id, sync_key),
  unique key uk_classroom_no (tenant_id, obs_no),
  key idx_classroom_child (child_id, observed_at),
  key idx_classroom_school (school_tenant_id, status)
) engine=innodb comment='课堂快评';

-- 8 跨机构转介闭环
create table if not exists focus_cross_org_referral (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（发起租户）',
  referral_no varchar(24) not null comment '转介编号（RL-YYMM-0001）',
  child_id bigint default null comment '儿童ID（筛查转介可空）',
  global_id bigint default null comment '主索引ID（可空）',
  from_tenant_id varchar(20) not null comment '发起租户',
  to_tenant_id varchar(20) not null comment '接收租户',
  source_type char(1) not null default '2' comment '来源（1筛查转介 2机构转介 3手动）',
  source_screen_id bigint default null comment '来源筛查记录ID',
  source_referral_id bigint default null comment '来源 v1.0 转介ID（只读兼容）',
  share_scope char(1) not null default '1' comment '共享范围（1仅报告摘要 2报告全文 3评估 4计划）',
  share_days smallint not null default 30 comment '共享天数（筛查默认30，可配上限90；机构间1–30）',
  purpose varchar(500) not null comment '转介用途',
  status char(1) not null default '0' comment '状态（0草稿 1待家长确认 2待接收 3已接案 4服务中 5已完成 6已关闭）',
  close_type char(1) default null comment '关闭类型（1家长拒绝 2接收拒绝 3超时过期 4发起方撤回 5其他）',
  close_reason varchar(500) default null comment '关闭原因',
  expire_at datetime default null comment '当前阶段到期时间',
  remind_at datetime default null comment '提醒时间（到期前24小时）',
  remind_sent_at datetime default null comment '提醒发送时间（SDD 增补，幂等）',
  parent_guardian_id bigint default null comment '确认家长ID',
  parent_confirmed_at datetime default null comment '家长确认时间',
  reject_reason varchar(500) default null comment '拒收原因',
  accepted_by bigint default null comment '接案人ID',
  accepted_at datetime default null comment '接案时间',
  service_started_at datetime default null comment '开始服务时间',
  finished_at datetime default null comment '完成时间',
  grant_id bigint default null comment '共享授权ID',
  parent_referral_id bigint default null comment '重发来源旧单ID',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_referral_loop_no (referral_no),
  key idx_ref_loop_to (to_tenant_id, status),
  key idx_ref_loop_from (from_tenant_id, status),
  key idx_ref_loop_screen (source_screen_id, status),
  key idx_ref_loop_expire (status, expire_at),
  key idx_ref_loop_parent (parent_referral_id)
) engine=innodb comment='跨机构转介闭环';

-- 9 跨机构共享授权
create table if not exists focus_data_share_grant (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（固定000000，平台级）',
  grant_no varchar(24) not null comment '授权编号（SG-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  global_id bigint default null comment '主索引ID',
  from_tenant_id varchar(20) not null comment '授权方租户',
  to_tenant_id varchar(20) not null comment '接收方租户',
  source_referral_id bigint default null comment '来源转介单ID',
  scopes_json json not null comment '授权范围（档案摘要/评估/报告/计划 + 字段范围）',
  share_days smallint not null comment '授权天数（1–30）',
  start_time datetime not null comment '开始时间',
  expire_at datetime not null comment '到期时间',
  purpose varchar(500) not null comment '用途',
  status char(1) not null default '1' comment '状态（1有效 2已撤销 3已过期）',
  parent_guardian_id bigint not null comment '授权家长ID（主监护人）',
  receiver_confirmed_by bigint default null comment '接收机构确认人',
  receiver_confirmed_at datetime default null comment '接收机构确认时间',
  renew_count tinyint not null default 0 comment '续期次数',
  last_renew_at datetime default null comment '最近续期时间',
  revoked_by bigint default null comment '撤回人',
  revoke_reason varchar(500) default null comment '撤回原因',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_grant_no (grant_no),
  key idx_grant_target (child_id, to_tenant_id, status),
  key idx_grant_guardian (parent_guardian_id, status),
  key idx_grant_expire (status, expire_at)
) engine=innodb comment='跨机构共享授权';

-- 10 全域儿童主索引
create table if not exists focus_child_global_index (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（固定000000，平台级）',
  global_no varchar(24) not null comment '主索引编号（GL-YYYY-######）',
  name_enc varchar(200) not null comment '姓名（加密）',
  name_hash varchar(64) not null comment '姓名哈希（匹配键）',
  phone_hash varchar(64) default null comment '监护人手机号哈希（匹配键）',
  guardian_phone_enc varchar(255) default null comment '监护人手机号（加密）',
  guardian_name varchar(50) default null comment '监护人姓名',
  guardian_id_tail4 char(4) default null comment '监护人证件尾号4位',
  birth_date date not null comment '出生日期',
  region_code varchar(20) default null comment '行政区划码',
  status char(1) not null default '1' comment '状态（1正常 2已合并 3已停用）',
  duplicate_candidate_flag char(1) not null default '0' comment '是否存在疑似重复候选（只提示不合并）',
  merged_into_id bigint default null comment '合并入主索引ID',
  merged_at datetime default null comment '合并时间',
  remark varchar(500) default null comment '备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_global_no (global_no),
  key idx_global_match (name_hash, phone_hash, birth_date),
  key idx_global_region (region_code, status)
) engine=innodb comment='全域儿童主索引（平台级）';

create table if not exists focus_screen_lead (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  lead_no varchar(24) not null comment '线索编号（LD-YYYYMMDD-0001）',
  screen_id bigint comment '来源筛查记录ID',
  child_name varchar(50) comment '儿童姓名（脱敏展示）',
  guardian_phone_enc varchar(255) comment '监护人手机号（加密）',
  guardian_phone_hash varchar(64) comment '监护人手机号哈希',
  source char(1) not null default '1' comment '来源（1筛查转介 2手动）',
  owner_user_id bigint comment '归属线索负责人',
  status char(1) not null default '0' comment '状态（0待联系 1已预约 2已到店 3已评估 4已关闭）',
  last_follow_at datetime comment '最近跟进时间',
  closed_reason char(1) comment '关闭原因（1已建档 2家长放弃 3联系不上 4重复线索 5其他）',
  converted_child_id bigint comment '转建档后的儿童ID',
  data_source char(1) not null default '1' comment '来源（focus_data_source_2：1筛查 9AI 10模拟）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_screen_lead_no (tenant_id, lead_no),
  key idx_lead_screen (tenant_id, screen_id),
  key idx_lead_status_owner (tenant_id, status, owner_user_id)
) engine=innodb comment='机构筛查线索';

create table if not exists focus_screen_lead_follow (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  lead_id bigint not null comment '线索ID',
  from_status char(1) comment '原状态',
  to_status char(1) not null comment '新状态',
  note varchar(500) comment '跟进说明',
  operator_id bigint not null comment '操作人ID',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_lead_follow (lead_id, create_time),
  key idx_lead_follow_operator (operator_id)
) engine=innodb comment='筛查线索跟进记录（只追加）';

create table if not exists focus_screen_model_version (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  version_no varchar(20) not null comment '模型版本号',
  name varchar(100) not null comment '模型版本名称',
  online_date date comment '上线日期',
  age_range_min tinyint comment '适用年龄下限',
  age_range_max tinyint comment '适用年龄上限',
  threshold_json json comment '阈值配置',
  model_desc varchar(500) comment '模型说明',
  status char(1) not null default '0' comment '状态（0草稿 1已上线 2已下线 3已回滚）',
  is_current char(1) not null default '0' comment '是否当前生效版本（0否 1是）',
  rollback_from_id bigint comment '回滚来源版本ID',
  published_by bigint comment '发布人ID',
  published_at datetime comment '发布时间',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_screen_model_ver (tenant_id, version_no),
  key idx_screen_model_current (tenant_id, is_current),
  key idx_screen_model_status (tenant_id, status)
) engine=innodb comment='筛查模型与阈值版本';

create table if not exists focus_assist_annotation (
  id bigint not null comment '主键ID（annotation_id）',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  exam_id bigint not null comment '辅助检查单ID',
  start_ms int not null comment '开始毫秒',
  end_ms int not null comment '结束毫秒',
  behavior_tag char(1) not null comment '行为标签（focus_behavior_tag）',
  annotator char(1) not null comment '标注人（1A 2B）',
  confidence decimal(4,2) comment '置信度/一致度',
  note varchar(200) comment '标注备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_annot_exam_annotator (exam_id, annotator),
  key idx_annot_exam_tag (exam_id, behavior_tag)
) engine=innodb comment='行为标注明细';

create table if not exists focus_device (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  device_no varchar(50) not null comment '设备编号',
  name varchar(100) not null comment '设备名称',
  device_type char(1) not null default '4' comment '设备类型（1眼动仪 2脑电仪 3平板 4其他）',
  model varchar(100) comment '设备型号',
  calibrate_date date comment '校准日期',
  status char(1) not null default '1' comment '状态（1启用 2停用 3维护）',
  last_used_at datetime comment '最近使用时间',
  remark varchar(500) comment '备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_device_no (tenant_id, device_no),
  key idx_device_status_type (tenant_id, status, device_type)
) engine=innodb comment='设备台账';

create table if not exists focus_dtx_scene (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  scene_code varchar(30) not null comment '场景编码',
  name varchar(100) not null comment '场景名称',
  version_no varchar(20) not null comment '版本号',
  scene_type char(1) not null comment '场景类型（1 VR社交情景 2 互动游戏化 3 大模型对话）',
  target_skills_json json comment '目标技能',
  carrier char(1) not null default '1' comment '载体（1 WebXR 2 桌面降级 3 平板）',
  age_range varchar(20) comment '适用年龄',
  duration_min tinyint comment '建议时长（分钟）',
  script_json json comment '场景脚本',
  difficulty_json json comment '难度配置',
  completion_rule varchar(500) comment '完成规则',
  assets_license_json json comment '素材授权信息',
  accessibility_json json comment '无障碍配置（四项布尔）',
  sensitivity_version varchar(20) comment '敏感词版本',
  status char(1) not null default '0' comment '状态（0草稿 1待审 2已上架 3已下架）',
  review_record_json json comment '审核记录',
  template_id bigint comment '来源模板ID',
  is_simulated char(1) not null default '0' comment '是否模拟数据（0否 1是）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_dtx_scene_ver (tenant_id, scene_code, version_no),
  key idx_dtx_scene_status (tenant_id, status, scene_type)
) engine=innodb comment='数字疗法场景库';

create table if not exists focus_dtx_rx_scene (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  rx_id bigint not null comment '处方ID',
  scene_id bigint not null comment '场景ID',
  scene_version varchar(20) not null comment '场景版本快照',
  sort_order tinyint not null default 0 comment '排序',
  target_goal_id bigint comment '对应目标ID',
  params_json json comment '难度/时长覆盖参数',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_rx_scene (rx_id, scene_id),
  key idx_rx_scene_sort (rx_id, sort_order)
) engine=innodb comment='数字疗法处方场景明细';

create table if not exists focus_dtx_dialog_summary (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  session_id varchar(64) not null comment '场次ID',
  turn_count int not null default 0 comment '对话轮次',
  summary_text varchar(1000) comment '对话摘要（不含原文/音频）',
  safety_flag char(1) not null default '0' comment '安全标记（0正常 1敏感词 2家长求助 3需人工介入）',
  engine_type char(1) not null default '1' comment '引擎类型（1预置 2大模型）',
  model_version varchar(50) comment '模型版本',
  reviewed_flag char(1) not null default '0' comment '是否已抽检（0否 1是）',
  reviewer_id bigint comment '抽检人',
  review_time datetime comment '抽检时间',
  ai_flag char(1) not null default '0' comment '是否 AI 生成（0否 1是）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_dialog_session_turn (session_id, turn_count),
  key idx_dialog_safety_review (safety_flag, reviewed_flag)
) engine=innodb comment='数字疗法对话摘要与抽检';

create table if not exists focus_family_guardian (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（固定000000）',
  phone_enc varchar(255) not null comment '手机号（加密）',
  phone_hash varchar(64) not null comment '手机号哈希',
  name varchar(50) comment '姓名（脱敏存储）',
  relation char(1) comment '与儿童关系（1父 2母 3祖辈 4其他）',
  status char(1) not null default '1' comment '状态（1正常 2已注销）',
  privacy_agreed_at datetime comment '隐私政策同意时间',
  last_login_at datetime comment '最近登录时间',
  notify_pref_json json comment '通知偏好',
  data_source char(1) not null default '6' comment '来源（focus_data_source_2）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_guardian_phone (phone_hash),
  key idx_guardian_status (status)
) engine=innodb comment='家长账号（跨租户）';

create table if not exists focus_family_binding (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（儿童所属机构）',
  guardian_id bigint not null comment '家长账号ID',
  child_id bigint not null comment '儿童ID',
  bind_source char(1) not null comment '绑定来源（1邀请码 2二维码 3治疗师派发）',
  is_primary char(1) not null default '0' comment '是否主监护人（0否 1是）',
  status char(1) not null default '1' comment '状态（1已绑定 2已解绑）',
  bind_at datetime comment '绑定时间',
  unbind_at datetime comment '解绑时间',
  unbind_reason varchar(500) comment '解绑原因',
  permissions_json json comment '权限集合',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_bind_guardian (guardian_id, status),
  key idx_bind_tenant_child (tenant_id, child_id, status),
  key idx_bind_child_primary (child_id, is_primary)
) engine=innodb comment='家长-儿童绑定（跨租户）';

create table if not exists focus_home_task_checkin (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  task_id bigint not null comment '任务ID',
  guardian_id bigint not null comment '打卡家长ID',
  content_text varchar(1000) comment '打卡文字内容',
  media_ids_json json comment '打卡媒体文件ID数组',
  media_duration_sec int not null default 0 comment '媒体时长（秒）',
  checkin_at datetime not null comment '打卡时间',
  is_late char(1) not null default '0' comment '是否超期（0否 1是）',
  late_flag char(1) not null default '0' comment '迟到标记（0否 1是）',
  audit_remark varchar(200) comment '审核备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_checkin_task (task_id),
  key idx_checkin_guardian (guardian_id, checkin_at)
) engine=innodb comment='家庭任务打卡';

create table if not exists focus_home_task_comment (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  task_id bigint not null comment '任务ID',
  checkin_id bigint comment '打卡ID',
  author_id bigint not null comment '点评人ID',
  content varchar(1000) comment '点评内容',
  voice_file_id bigint comment '语音点评文件ID',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_comment_task_time (task_id, create_time),
  key idx_comment_author (author_id)
) engine=innodb comment='家庭任务点评（只追加）';

create table if not exists focus_supervision_appointment (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  guardian_id bigint not null comment '家长ID',
  child_id bigint not null comment '儿童ID',
  prefer_slots_json json comment '期望时段',
  question_desc varchar(1000) comment '问题描述',
  status char(1) not null default '0' comment '状态（0待确认 1已确认 2已完成 3已取消）',
  confirm_time datetime comment '确认时间',
  way char(1) comment '方式（1电话 2到店 3线上）',
  therapist_id bigint comment '治疗师ID',
  cancel_reason varchar(500) comment '取消原因',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_sup_guardian (tenant_id, guardian_id, status),
  key idx_sup_therapist (therapist_id, status)
) engine=innodb comment='远程督导预约';

create table if not exists focus_guidance_content (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  content_no varchar(24) not null comment '内容编号',
  title varchar(200) not null comment '标题',
  dimension varchar(20) not null comment '维度（专注/情绪/社交/语言/生活自理）',
  age_min tinyint comment '年龄下限',
  age_max tinyint comment '年龄上限',
  scene_tags_json json comment '场景标签',
  content_type char(1) not null comment '类型（1图文 2短视频）',
  media_ids_json json comment '媒体文件ID数组',
  body longtext comment '正文内容',
  status char(1) not null default '0' comment '状态（0草稿 1待审 2已上架 3已下架）',
  author_id bigint comment '作者ID',
  reviewer_id bigint comment '审核人ID',
  view_count int not null default 0 comment '浏览次数',
  is_ai_generated char(1) not null default '0' comment '是否 AI 生成（0否 1是）',
  ai_flag char(1) not null default '0' comment '是否带 AI 标识（0否 1是）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_guidance_no (tenant_id, content_no),
  key idx_guidance_status_dim (tenant_id, status, dimension, age_min)
) engine=innodb comment='居家干预指导库';

create table if not exists focus_family_observation (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  child_id bigint not null comment '儿童ID',
  guardian_id bigint not null comment '家长ID',
  scene char(1) not null comment '场景（1家庭 2外出）',
  behavior_tags_json json comment '行为标签',
  freq_or_duration varchar(100) comment '频次或时长',
  context_desc varchar(1000) comment '情境描述',
  photo_file_ids_json json comment '照片文件ID数组',
  status char(1) not null default '1' comment '状态（1已提交 2已复核 3已退回）',
  reviewer_id bigint comment '复核人',
  review_comment varchar(500) comment '复核意见',
  mirror_observation_id bigint comment '对应专业观察镜像ID',
  data_source char(1) not null default '6' comment '来源（focus_data_source_2，6家庭）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_famobs_child_time (tenant_id, child_id, create_time),
  key idx_famobs_guardian (guardian_id),
  key idx_famobs_mirror (mirror_observation_id)
) engine=innodb comment='家庭观察记录';

create table if not exists focus_strategy_template (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  tpl_no varchar(24) not null comment '模板编号',
  category char(1) not null comment '分类（1视觉支持 2任务分解 3社交故事 4代币强化 5感统调节 6沟通支持）',
  title varchar(200) not null comment '标题',
  scene_desc varchar(500) comment '适用场景',
  steps_json json comment '步骤',
  materials_json json comment '材料',
  caution varchar(500) comment '注意事项',
  is_system char(1) not null default '0' comment '是否系统内置（0否 1是）',
  status char(1) not null default '0' comment '状态（0草稿 1已上架 2已下架）',
  is_ai_generated char(1) not null default '0' comment '是否 AI 生成（0否 1是）',
  ai_flag char(1) not null default '0' comment '是否带 AI 标识（0否 1是）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_strategy_tpl_no (tenant_id, tpl_no),
  key idx_strategy_tpl_cat (tenant_id, category, status)
) engine=innodb comment='支持策略模板库';

create table if not exists focus_support_strategy_card (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  card_no varchar(24) not null comment '策略卡编号',
  child_id bigint not null comment '儿童ID',
  iep_plan_id bigint comment 'IEP计划ID',
  iep_version int comment 'IEP版本',
  goal_id bigint comment '目标ID',
  school_tenant_id varchar(20) comment '学校租户编号',
  created_by bigint comment '创建人',
  source char(1) not null comment '来源（1模板 2目标一键生成 3AI生成 4自定义）',
  template_id bigint comment '模板ID',
  visual_support text comment '视觉支持',
  task_breakdown text comment '任务分解',
  seat_env text comment '座位与环境',
  reinforcement text comment '强化方式',
  exit_criteria text comment '退出标准',
  quick_eval_suggest text comment '快评建议',
  status char(1) not null default '0' comment '状态（0草稿 1已确认 2已停用）',
  ai_flag char(1) not null default '0' comment '是否带 AI 标识（0否 1是）',
  confirmed_by bigint comment '确认人',
  confirmed_at datetime comment '确认时间',
  used_count int not null default 0 comment '使用次数',
  last_used_at datetime comment '最近使用时间',
  version_no int not null default 1 comment '版本号',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_strategy_card_no (tenant_id, card_no),
  key idx_card_child_goal (child_id, goal_id, status),
  key idx_card_plan_ver (iep_plan_id, iep_version)
) engine=innodb comment='课堂适配策略卡';

create table if not exists focus_itinerant_record (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  record_no varchar(24) not null comment '巡回记录编号',
  itinerant_teacher_id bigint not null comment '巡回教师ID',
  school_tenant_id varchar(20) not null comment '学校租户编号',
  child_id bigint comment '儿童ID（可空，校级记录）',
  visit_at datetime not null comment '到访时间',
  problem varchar(1000) comment '问题描述',
  suggestion varchar(1000) comment '指导建议',
  next_plan varchar(1000) comment '下一步计划',
  purpose_tag varchar(100) comment '目的标签',
  status char(1) not null default '1' comment '状态（1已提交 2已阅）',
  append_json json comment '追加跟进记录数组',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_itinerant_no (tenant_id, record_no),
  key idx_itinerant_teacher (itinerant_teacher_id, visit_at),
  key idx_itinerant_school (school_tenant_id, visit_at)
) engine=innodb comment='巡回指导记录';

create table if not exists focus_child_index_link (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  global_id bigint not null comment '主索引ID',
  child_id bigint not null comment '儿童ID',
  source_type char(1) not null comment '来源（1筛查 2机构建档 3学校）',
  link_status char(1) not null default '1' comment '状态（1有效 2已拆分 3已回滚）',
  linked_at datetime not null comment '挂接时间',
  unlinked_at datetime comment '解除挂接时间',
  operator_id bigint comment '操作人',
  remark varchar(500) comment '备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_link_global (global_id, link_status),
  key idx_link_tenant_child (tenant_id, child_id, link_status)
) engine=innodb comment='主索引挂接（平台级）';

create table if not exists focus_referral_event (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  referral_id bigint not null comment '转介单ID',
  action varchar(20) not null comment '动作（draft/submit/confirm/reject/accept/start/complete/close/expire/withdraw/resend）',
  operator_id bigint comment '操作人',
  note varchar(500) comment '事件说明',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_ref_event_time (referral_id, create_time),
  key idx_ref_event_operator (operator_id)
) engine=innodb comment='转介事件（只追加）';

create table if not exists focus_data_access_log (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（访问方）',
  grant_id bigint not null comment '授权ID',
  child_id bigint not null comment '儿童ID',
  to_tenant_id varchar(20) not null comment '访问租户',
  user_id bigint comment '访问用户',
  scope_key varchar(30) comment '访问范围键',
  access_time datetime not null comment '访问时间',
  access_desc varchar(200) comment '访问说明',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_access_grant_time (grant_id, access_time),
  key idx_access_tenant_time (to_tenant_id, access_time),
  key idx_access_user (user_id)
) engine=innodb comment='授权访问日志（只追加）';

create table if not exists focus_eval_reference (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（引用方）',
  ref_no varchar(24) not null comment '复用引用编号',
  grant_id bigint not null comment '共享授权ID',
  source_tenant_id varchar(20) not null comment '来源租户',
  to_tenant_id varchar(20) not null comment '引用租户',
  source_assessment_id bigint not null comment '源评估ID',
  source_assessment_no varchar(24) comment '源评估编号',
  source_date date comment '源评估日期',
  source_scores_json json comment '源评估只读快照',
  referenced_by bigint comment '引用人',
  referenced_at datetime comment '引用时间',
  purpose varchar(500) comment '引用用途',
  is_reassessment char(1) not null default '0' comment '是否复评（0否 1是）',
  new_assessment_id bigint comment '复评新建评估ID',
  status char(1) not null default '1' comment '状态（1有效 2已失效）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_eval_ref_no (ref_no),
  key idx_eval_ref_grant (grant_id),
  key idx_eval_ref_source (source_assessment_id),
  key idx_eval_ref_to (to_tenant_id, status)
) engine=innodb comment='评估复用引用（跨租户）';

create table if not exists focus_collab_team (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（主责机构）',
  child_id bigint not null comment '儿童ID',
  name varchar(200) not null comment '团队名称',
  status char(1) not null default '1' comment '状态（1进行中 2已解散）',
  created_by bigint comment '创建人',
  created_at datetime comment '创建时间',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_team_child_status (child_id, status),
  key idx_team_tenant (tenant_id)
) engine=innodb comment='五维协同团队（P1）';

create table if not exists focus_collab_member (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  team_id bigint not null comment '团队ID',
  role_dim char(1) not null comment '角色维度（1医 2教 3康 4家 5社）',
  member_type char(1) not null comment '成员类型（1平台用户 2家长）',
  member_id_ref bigint not null comment '成员ID引用',
  scope_json json comment '授权范围',
  join_at datetime comment '加入时间',
  leave_at datetime comment '离开时间',
  invited_by bigint comment '邀请人',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_member_team (team_id),
  key idx_member_ref (member_type, member_id_ref),
  key idx_member_role (role_dim)
) engine=innodb comment='协同成员（P1）';

create table if not exists focus_collab_task (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  team_id bigint not null comment '团队ID',
  title varchar(200) not null comment '任务标题',
  assignee_member_id bigint comment '经办成员ID',
  due_date date comment '截止日期',
  status char(1) not null default '0' comment '状态（0待办 1进行中 2已完成 3已取消）',
  description varchar(1000) comment '任务说明',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_ctask_team_status (team_id, status),
  key idx_ctask_assignee (assignee_member_id),
  key idx_ctask_due (due_date)
) engine=innodb comment='协同任务（P1）';

create table if not exists focus_collab_meeting (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  team_id bigint not null comment '团队ID',
  meeting_at datetime not null comment '会议时间',
  form char(1) comment '形式（1线上 2线下）',
  participants_json json comment '参会人员',
  minutes longtext comment '会议纪要',
  next_follow varchar(1000) comment '后续跟进',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_cmeeting_team_time (team_id, meeting_at)
) engine=innodb comment='协同会议（P1）';

create table if not exists focus_metric_definition (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（固定000000）',
  metric_code varchar(50) not null comment '指标编码',
  name varchar(100) not null comment '指标名称',
  definition_text varchar(1000) comment '口径定义',
  formula_json json comment '计算公式',
  unit varchar(20) comment '单位',
  format varchar(20) comment '展示格式',
  source_hint varchar(200) comment '数据来源提示',
  status char(1) not null default '0' comment '状态（0草稿 1已发布 2停用）',
  version_no varchar(20) not null comment '版本号',
  published_at datetime comment '发布时间',
  published_by bigint comment '发布人',
  owner varchar(50) comment '口径负责人',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_metric_ver (metric_code, version_no),
  key idx_metric_status (metric_code, status),
  key idx_metric_published (published_at)
) engine=innodb comment='标准指标口径（平台级，P1）';

-- 2.0 既有表增量改造（12 张表；幂等：information_schema 判断后再 ALTER）
drop procedure if exists sp_focus_2_add_col;
delimiter $$
create procedure sp_focus_2_add_col(in p_table varchar(64), in p_col varchar(64), in p_ddl text)
begin
  if not exists (select 1 from information_schema.columns where table_schema = database() and table_name = p_table and column_name = p_col) then
    set @s = concat('alter table `', p_table, '` add column ', p_ddl);
    prepare stmt from @s; execute stmt; deallocate prepare stmt;
  end if;
end$$
drop procedure if exists sp_focus_2_add_idx$$
create procedure sp_focus_2_add_idx(in p_table varchar(64), in p_idx varchar(64), in p_cols varchar(255))
begin
  if not exists (select 1 from information_schema.statistics where table_schema = database() and table_name = p_table and index_name = p_idx) then
    set @s = concat('alter table `', p_table, '` add index `', p_idx, '` (', p_cols, ')');
    prepare stmt from @s; execute stmt; deallocate prepare stmt;
  end if;
end$$
delimiter ;
call sp_focus_2_add_col('focus_child', 'gl_id', 'gl_id bigint default null comment ''全域儿童主索引ID''');
call sp_focus_2_add_col('focus_child', 'index_link_status', 'index_link_status char(1) not null default ''0'' comment ''主索引挂接状态（0未挂接 1已挂接 2已拆分 3待复核）''');
call sp_focus_2_add_col('focus_child', 'primary_guardian_id', 'primary_guardian_id bigint default null comment ''主监护人ID''');
call sp_focus_2_add_col('focus_consent_record', 'scope_withdraw_json', 'scope_withdraw_json json default null comment ''单项撤回记录（scopeBit、时间、原因）''');
call sp_focus_2_add_col('focus_referral', 'cross_org_referral_id', 'cross_org_referral_id bigint default null comment ''对应 2.0 跨机构转介ID（只读兼容回填）''');
call sp_focus_2_add_col('focus_assessment', 'assist_summary_json', 'assist_summary_json json default null comment ''辅助检查只读快照''');
call sp_focus_2_add_col('focus_assessment', 'source_eval_ref_id', 'source_eval_ref_id bigint default null comment ''评估复用引用ID''');
call sp_focus_2_add_col('focus_assessment', 'is_reassessment', 'is_reassessment char(1) not null default ''0'' comment ''是否复评（0否 1是）''');
call sp_focus_2_add_col('focus_stage_review', 'reference_basis_json', 'reference_basis_json json default null comment ''课堂快评/策略卡/家庭训练只读快照''');
call sp_focus_2_add_col('focus_observation', 'mirror_from_type', 'mirror_from_type char(1) default null comment ''镜像来源类型（4家庭 5学校）''');
call sp_focus_2_add_col('focus_observation', 'mirror_from_id', 'mirror_from_id bigint default null comment ''镜像来源记录ID''');
call sp_focus_2_add_col('focus_schedule', 'resource_type', 'resource_type char(1) not null default ''1'' comment ''资源类型（1常规 2资源教室）''');
call sp_focus_2_add_col('focus_schedule', 'room_id', 'room_id bigint default null comment ''资源教室ID''');
call sp_focus_2_add_col('focus_schedule', 'is_pullout', 'is_pullout char(1) not null default ''0'' comment ''是否抽离（0否 1是）''');
call sp_focus_2_add_col('focus_training_session', 'resource_type', 'resource_type char(1) not null default ''1'' comment ''资源类型（1常规 2资源教室）''');
call sp_focus_2_add_col('focus_training_session', 'room_id', 'room_id bigint default null comment ''资源教室ID''');
call sp_focus_2_add_col('focus_training_session', 'is_pullout', 'is_pullout char(1) not null default ''0'' comment ''是否抽离（0否 1是）''');
call sp_focus_2_add_col('focus_report', 'section_meta_json', 'section_meta_json json default null comment ''v2报告区块元数据''');
call sp_focus_2_add_col('focus_report', 'snapshot_version', 'snapshot_version tinyint not null default ''1'' comment ''报告快照版本（2.0写2）''');
call sp_focus_2_add_col('focus_data_grant', 'migrated_grant_id', 'migrated_grant_id bigint default null comment ''迁移后的共享授权ID''');
call sp_focus_2_add_col('focus_data_grant', 'migrated_at', 'migrated_at datetime default null comment ''迁移时间''');
call sp_focus_2_add_col('focus_ai_generation_log', 'sample_flag', 'sample_flag char(1) not null default ''0'' comment ''是否抽检样本（0否 1是）''');
call sp_focus_2_add_col('focus_ai_generation_log', 'review_status', 'review_status char(1) not null default ''0'' comment ''抽检状态（0未抽检 1合格 2需整改）''');
call sp_focus_2_add_col('focus_ai_generation_log', 'reviewer_id', 'reviewer_id bigint default null comment ''抽检人''');
call sp_focus_2_add_col('focus_ai_generation_log', 'review_time', 'review_time datetime default null comment ''抽检时间''');
call sp_focus_2_add_col('focus_audit_log', 'reason', 'reason varchar(500) default null comment ''强制原因（VIDEO_DELETE/INDEX_MERGE/INDEX_SPLIT/GRANT_REVOKE/SAFETY_EVENT/LEAD_CLOSE/REFERRAL_CLOSE等）''');
call sp_focus_2_add_idx('focus_child', 'idx_child_gl', 'tenant_id, gl_id');
call sp_focus_2_add_idx('focus_assessment', 'idx_assess_eval_ref', 'source_eval_ref_id');
call sp_focus_2_add_idx('focus_observation', 'idx_obs_mirror', 'mirror_from_type, mirror_from_id');
call sp_focus_2_add_idx('focus_schedule', 'idx_sched_room', 'tenant_id, resource_type, room_id, plan_date');
call sp_focus_2_add_idx('focus_ai_generation_log', 'idx_ai_review', 'tenant_id, review_status, create_time');
drop procedure if exists sp_focus_2_add_col;
drop procedure if exists sp_focus_2_add_idx;
