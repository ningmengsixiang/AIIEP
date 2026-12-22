-- =====================================================================
-- V2_0_05 数据迁移：v1.0 跨机构授权 focus_data_grant → 2.0 共享授权 focus_data_share_grant
-- 依据：SDD 2.0 数据迁移（只迁 status=1 且 expire_time>now 的有效记录；scope 位
--       1 档案摘要 → "1"、8 报告 → "2"、2 评估 → "3"、4 计划 → "4"；expire_time 保留；
--       回写 migrated_grant_id/migrated_at 供追溯；旧表保留只读；校验输出条数与差异明细）
-- 幂等：插入 NOT EXISTS 目标ID；回填仅 migrated_grant_id is null；可重复执行 3 次结果一致
-- 说明：grant_no 使用 SG-M<旧ID> 确定性编号，避免与 2.0 已生成的 SG-YYMM-xxxx 正式流水冲突
-- =====================================================================

-- 1) 迁移有效旧授权（id 沿用旧记录 ID，便于审计追溯）
insert into focus_data_share_grant (
  id, tenant_id, grant_no, child_id, global_id, from_tenant_id, to_tenant_id, source_referral_id,
  scopes_json, share_days, start_time, expire_at, purpose, status, parent_guardian_id,
  receiver_confirmed_by, receiver_confirmed_at, renew_count, last_renew_at, revoked_by, revoke_reason,
  del_flag, create_dept, create_by, create_time, update_by, update_time
)
select
  g.id,
  '000000',
  concat('SG-M', g.id),
  g.child_id,
  (select c.gl_id from focus_child c
    where c.tenant_id = g.from_tenant_id and c.id = g.child_id limit 1),
  g.from_tenant_id,
  g.to_tenant_id,
  null,
  cast(concat('[', concat_ws(',',
    if((g.scopes & 1) > 0, '"1"', null),
    if((g.scopes & 8) > 0, '"2"', null),
    if((g.scopes & 2) > 0, '"3"', null),
    if((g.scopes & 4) > 0, '"4"', null)
  ), ']') as json),
  greatest(1, datediff(g.expire_time, g.start_time)),
  g.start_time,
  g.expire_time,
  coalesce(nullif(trim(g.reason), ''), 'v1.0 授权迁移'),
  '1',
  0,
  0,
  coalesce(g.create_time, now()),
  0,
  null,
  null,
  null,
  '0',
  g.create_dept,
  g.create_by,
  coalesce(g.create_time, now()),
  g.update_by,
  now()
from focus_data_grant g
where g.status = '1'
  and g.expire_time > now()
  and g.del_flag = '0'
  and g.migrated_grant_id is null
  and not exists (
    select 1 from focus_data_share_grant sg where sg.id = g.id
  );

-- 2) 回写旧表迁移标记（仅处理仍为空的记录；已迁移记录不重复更新）
update focus_data_grant g
join focus_data_share_grant sg
  on sg.id = g.id and sg.grant_no = concat('SG-M', g.id)
set g.migrated_grant_id = sg.id,
    g.migrated_at = coalesce(g.migrated_at, now()),
    g.update_time = now()
where g.status = '1'
  and g.expire_time > now()
  and g.del_flag = '0'
  and g.migrated_grant_id is null;

-- 3) 校验：条数汇总
select 'eligible_old_grants' as check_item,
       count(*) as cnt
from focus_data_grant
where status = '1' and expire_time > now() and del_flag = '0';

select 'migrated_grant_marked' as check_item,
       count(*) as cnt
from focus_data_grant
where migrated_grant_id is not null;

select 'pending_unmigrated_eligible' as check_item,
       count(*) as cnt
from focus_data_grant
where status = '1' and expire_time > now() and del_flag = '0' and migrated_grant_id is null;

select 'migrated_share_grants' as check_item,
       count(*) as cnt
from focus_data_share_grant
where tenant_id = '000000' and grant_no like 'SG-M%' and del_flag = '0';

-- 4) 校验：差异明细（目标行缺失 / 字段不一致 / 未迁移的有效旧授权）
select 'DIFF_MIGRATED_ROW' as diff_type,
       g.id as old_id, g.grant_no as old_grant_no,
       g.scopes as old_scopes, g.expire_time as old_expire_time,
       sg.id as share_id, sg.grant_no as share_grant_no,
       sg.scopes_json as share_scopes_json, sg.expire_at as share_expire_at,
       sg.status as share_status
from focus_data_grant g
left join focus_data_share_grant sg on sg.id = g.migrated_grant_id
where g.migrated_grant_id is not null
  and (
    sg.id is null
    or sg.status <> '1'
    or sg.child_id <> g.child_id
    or sg.from_tenant_id <> g.from_tenant_id
    or sg.to_tenant_id <> g.to_tenant_id
    or sg.expire_at <> g.expire_time
    or sg.start_time <> g.start_time
    or sg.scopes_json <> cast(concat('[', concat_ws(',',
         if((g.scopes & 1) > 0, '"1"', null),
         if((g.scopes & 8) > 0, '"2"', null),
         if((g.scopes & 2) > 0, '"3"', null),
         if((g.scopes & 4) > 0, '"4"', null)
       ), ']') as json)
  );

select 'DIFF_UNMIGRATED_ELIGIBLE' as diff_type,
       g.id as old_id, g.grant_no as old_grant_no, g.child_id,
       g.from_tenant_id, g.to_tenant_id, g.scopes, g.expire_time
from focus_data_grant g
where g.status = '1'
  and g.expire_time > now()
  and g.del_flag = '0'
  and g.migrated_grant_id is null;