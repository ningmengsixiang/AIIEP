package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusIepPlan;
import org.dromara.focus.domain.FocusTeamMeeting;
import org.dromara.focus.domain.bo.FocusMeetingArchiveBo;
import org.dromara.focus.domain.bo.FocusMeetingAttendeeBo;
import org.dromara.focus.domain.bo.FocusMeetingBo;
import org.dromara.focus.domain.bo.FocusMeetingSaveBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.GoalQuantifyValidator;
import org.dromara.focus.domain.vo.FocusMeetingAttendeeVo;
import org.dromara.focus.domain.vo.FocusMeetingVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusIepPlanMapper;
import org.dromara.focus.mapper.FocusTeamMeetingMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusMeetingService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 团队会议聚合服务实现（FocusTeamMeeting，T15；F4.5 / UC-16）。
 *
 * <ul>
 *   <li>会议绑定当前计划 + 版本快照（plan_id / plan_version / child_id），不可跨计划；</li>
 *   <li>参会人至少 2 人，签到由 attended 手工勾选；创建初始为 1 待补充纪要；</li>
 *   <li>归档需纪要 + 决议，归档后（status=2）不可再改 / 重复归档；</li>
 *   <li>列表 / 详情按儿童数据范围过滤，越权 40303 + scope_denied 审计；关键操作写审计（module=meeting）。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusMeetingServiceImpl implements IFocusMeetingService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final String OBJ_TYPE = "meeting";

    private final FocusTeamMeetingMapper baseMapper;
    private final FocusIepPlanMapper planMapper;
    private final FocusChildMapper childMapper;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;
    private final GoalQuantifyValidator goalValidator;
    private final JdbcTemplate jdbcTemplate;

    // ==================== 列表 / 详情 ====================

    @Override
    public TableDataInfo<FocusMeetingVo> queryPageList(FocusMeetingBo bo, PageQuery pageQuery) {
        FocusMeetingBo q = bo == null ? new FocusMeetingBo() : bo;
        PageQuery pq = pageQuery == null ? new PageQuery(1, 20) : pageQuery;
        String tenantId = tenantId();
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
        }
        Set<Long> nameMatched = null;
        String childName = StrUtil.trimToNull(q.getChildName());
        if (childName != null) {
            nameMatched = new HashSet<>(jdbcTemplate.queryForList(
                "select id from focus_child where tenant_id = ? and del_flag = '0' and name like ?",
                Long.class, tenantId, "%" + childName + "%"));
            if (nameMatched.isEmpty()) {
                return emptyPage(pq);
            }
        }
        LambdaQueryWrapper<FocusTeamMeeting> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusTeamMeeting::getTenantId, tenantId)
            .like(StrUtil.isNotBlank(q.getMeetingNo()), FocusTeamMeeting::getMeetingNo,
                StrUtil.trimToNull(q.getMeetingNo()))
            .eq(q.getPlanId() != null, FocusTeamMeeting::getPlanId, q.getPlanId())
            .eq(q.getChildId() != null, FocusTeamMeeting::getChildId, q.getChildId())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusTeamMeeting::getStatus, StrUtil.trimToNull(q.getStatus()))
            .eq(StrUtil.isNotBlank(q.getGuardianAttended()), FocusTeamMeeting::getGuardianAttended,
                StrUtil.trimToNull(q.getGuardianAttended()));
        if (q.getChildId() != null) {
            if (visible != null && !visible.contains(q.getChildId())) {
                return emptyPage(pq);
            }
            if (nameMatched != null && !nameMatched.contains(q.getChildId())) {
                return emptyPage(pq);
            }
        } else {
            if (visible != null) {
                if (nameMatched != null) {
                    visible.retainAll(nameMatched);
                    if (visible.isEmpty()) {
                        return emptyPage(pq);
                    }
                }
                lqw.in(FocusTeamMeeting::getChildId, visible);
            } else if (nameMatched != null) {
                lqw.in(FocusTeamMeeting::getChildId, nameMatched);
            }
        }
        lqw.orderByDesc(FocusTeamMeeting::getCreateTime).orderByDesc(FocusTeamMeeting::getId);
        Page<FocusTeamMeeting> page = baseMapper.selectPage(pq.build(), lqw);
        List<FocusMeetingVo> vos = convertList(tenantId, page.getRecords());
        Page<FocusMeetingVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusMeetingVo queryDetail(Long id) {
        String tenantId = tenantId();
        FocusTeamMeeting meeting = requireMeetingWithAccess(tenantId, id);
        List<FocusMeetingVo> vos = convertList(tenantId, List.of(meeting));
        return vos.isEmpty() ? null : vos.get(0);
    }

    // ==================== 新建 / 修改 / 归档 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(FocusMeetingSaveBo bo) {
        String tenantId = tenantId();
        FocusIepPlan plan = requirePlanForBind(tenantId, bo.getPlanId());
        validateAttendees(bo.getAttendees());
        goalValidator.assertTextClean(bo.getPlace(), bo.getMinutes(), bo.getDecision());
        Date now = new Date();
        FocusTeamMeeting meeting = new FocusTeamMeeting();
        meeting.setTenantId(tenantId);
        meeting.setMeetingNo(bizNoGenerator.nextMeetingNo());
        meeting.setPlanId(plan.getId());
        meeting.setPlanVersion(plan.getVersionNo() == null ? 1 : plan.getVersionNo());
        meeting.setChildId(plan.getChildId());
        meeting.setMeetingTime(bo.getMeetingTime());
        meeting.setPlace(StrUtil.trimToNull(bo.getPlace()));
        meeting.setHostUserId(bo.getHostUserId() == null ? currentUserId() : bo.getHostUserId());
        meeting.setAttendeesJson(attendeesJson(bo.getAttendees()));
        meeting.setGuardianAttended(StrUtil.blankToDefault(StrUtil.trimToNull(bo.getGuardianAttended()), "0"));
        meeting.setMinutes(StrUtil.trimToNull(bo.getMinutes()));
        meeting.setDecision(StrUtil.trimToNull(bo.getDecision()));
        meeting.setAttachmentIds(StrUtil.trimToNull(bo.getAttachmentIds()));
        meeting.setStatus(FocusConstants.MEETING_STATUS_PENDING);
        meeting.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        meeting.setCreateTime(now);
        meeting.setUpdateTime(now);
        baseMapper.insert(meeting);
        audit(tenantId, "add", meeting, null, snapshot(meeting));
        return meeting.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(FocusMeetingSaveBo bo) {
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("会议ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusTeamMeeting meeting = requireMeetingWithAccess(tenantId, bo.getId());
        assertEditable(meeting);
        if (bo.getPlanId() != null && !Objects.equals(meeting.getPlanId(), bo.getPlanId())) {
            throw new ServiceException("会议绑定计划不可变更", 400);
        }
        validateAttendees(bo.getAttendees());
        goalValidator.assertTextClean(bo.getPlace(), bo.getMinutes(), bo.getDecision());
        Map<String, Object> before = snapshot(meeting);
        Date now = new Date();
        String attendeesJson = attendeesJson(bo.getAttendees());
        String place = StrUtil.trimToNull(bo.getPlace());
        String minutes = StrUtil.trimToNull(bo.getMinutes());
        String decision = StrUtil.trimToNull(bo.getDecision());
        String attachmentIds = StrUtil.trimToNull(bo.getAttachmentIds());
        String guardianAttended = StrUtil.blankToDefault(
            StrUtil.trimToNull(bo.getGuardianAttended()), meeting.getGuardianAttended());
        Long hostUserId = bo.getHostUserId() == null ? meeting.getHostUserId() : bo.getHostUserId();
        LambdaUpdateWrapper<FocusTeamMeeting> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusTeamMeeting::getId, meeting.getId())
            .eq(FocusTeamMeeting::getTenantId, tenantId)
            .eq(FocusTeamMeeting::getStatus, FocusConstants.MEETING_STATUS_PENDING)
            .set(FocusTeamMeeting::getMeetingTime, bo.getMeetingTime())
            .set(FocusTeamMeeting::getPlace, place)
            .set(FocusTeamMeeting::getHostUserId, hostUserId)
            .set(FocusTeamMeeting::getAttendeesJson, attendeesJson)
            .set(FocusTeamMeeting::getGuardianAttended, guardianAttended)
            .set(FocusTeamMeeting::getMinutes, minutes)
            .set(FocusTeamMeeting::getDecision, decision)
            .set(FocusTeamMeeting::getAttachmentIds, attachmentIds)
            .set(FocusTeamMeeting::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("会议状态已变化，请刷新后重试", 40904);
        }
        meeting.setMeetingTime(bo.getMeetingTime());
        meeting.setPlace(place);
        meeting.setHostUserId(hostUserId);
        meeting.setAttendeesJson(attendeesJson);
        meeting.setGuardianAttended(guardianAttended);
        meeting.setMinutes(minutes);
        meeting.setDecision(decision);
        meeting.setAttachmentIds(attachmentIds);
        meeting.setUpdateTime(now);
        audit(tenantId, "edit", meeting, before, snapshot(meeting));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archive(Long id, FocusMeetingArchiveBo bo) {
        String tenantId = tenantId();
        FocusTeamMeeting meeting = requireMeetingWithAccess(tenantId, id);
        if (!FocusConstants.MEETING_STATUS_PENDING.equals(meeting.getStatus())) {
            throw new ServiceException("会议已归档，不可重复归档", 40904);
        }
        String minutes = StrUtil.trimToNull(bo == null ? null : bo.getMinutes());
        String decision = StrUtil.trimToNull(bo == null ? null : bo.getDecision());
        if (minutes == null) {
            throw new ServiceException("会议纪要不能为空", 400);
        }
        if (decision == null) {
            throw new ServiceException("会议决议不能为空", 400);
        }
        goalValidator.assertTextClean(minutes, decision);
        Map<String, Object> before = snapshot(meeting);
        Date now = new Date();
        LambdaUpdateWrapper<FocusTeamMeeting> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusTeamMeeting::getId, meeting.getId())
            .eq(FocusTeamMeeting::getTenantId, tenantId)
            .eq(FocusTeamMeeting::getStatus, FocusConstants.MEETING_STATUS_PENDING)
            .set(FocusTeamMeeting::getMinutes, minutes)
            .set(FocusTeamMeeting::getDecision, decision)
            .set(FocusTeamMeeting::getStatus, FocusConstants.MEETING_STATUS_ARCHIVED)
            .set(FocusTeamMeeting::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("会议状态已变化，请刷新后重试", 40904);
        }
        meeting.setMinutes(minutes);
        meeting.setDecision(decision);
        meeting.setStatus(FocusConstants.MEETING_STATUS_ARCHIVED);
        meeting.setUpdateTime(now);
        audit(tenantId, "archive", meeting, before, snapshot(meeting));
    }

    // ==================== 私有辅助 ====================

    private void validateAttendees(List<FocusMeetingAttendeeBo> attendees) {
        if (attendees == null || attendees.size() < 2) {
            throw new ServiceException("参会人至少 2 人", 400);
        }
        for (FocusMeetingAttendeeBo a : attendees) {
            if (a == null || StrUtil.isBlank(a.getName())) {
                throw new ServiceException("参会人姓名不能为空", 400);
            }
        }
    }

    private String attendeesJson(List<FocusMeetingAttendeeBo> attendees) {
        List<FocusMeetingAttendeeVo> normalized = new ArrayList<>();
        for (FocusMeetingAttendeeBo a : attendees) {
            FocusMeetingAttendeeVo vo = new FocusMeetingAttendeeVo();
            vo.setName(StrUtil.trim(a.getName()));
            vo.setRole(StrUtil.trimToNull(a.getRole()));
            vo.setAttended(Boolean.TRUE.equals(a.getAttended()));
            normalized.add(vo);
        }
        return JSONUtil.toJsonStr(normalized);
    }

    private void assertEditable(FocusTeamMeeting meeting) {
        if (!FocusConstants.MEETING_STATUS_PENDING.equals(meeting.getStatus())) {
            throw new ServiceException("会议已归档，不可修改", 40904);
        }
    }

    private List<FocusMeetingAttendeeVo> parseAttendees(String json) {
        if (StrUtil.isBlank(json)) {
            return new ArrayList<>();
        }
        try {
            List<FocusMeetingAttendeeVo> list = JSONUtil.toList(json, FocusMeetingAttendeeVo.class);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            log.warn("解析会议参会人失败 json={}", json);
            return new ArrayList<>();
        }
    }

    private List<FocusMeetingVo> convertList(String tenantId, List<FocusTeamMeeting> records) {
        if (records == null || records.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> planIds = new LinkedHashSet<>();
        Set<Long> childIds = new LinkedHashSet<>();
        Set<Long> userIds = new LinkedHashSet<>();
        for (FocusTeamMeeting m : records) {
            if (m.getPlanId() != null) {
                planIds.add(m.getPlanId());
            }
            if (m.getChildId() != null) {
                childIds.add(m.getChildId());
            }
            if (m.getHostUserId() != null) {
                userIds.add(m.getHostUserId());
            }
        }
        Map<Long, PlanBrief> plans = planBriefs(tenantId, planIds);
        Map<Long, ChildBrief> children = childBriefs(tenantId, childIds);
        Map<Long, String> users = userNames(userIds);
        List<FocusMeetingVo> vos = new ArrayList<>();
        for (FocusTeamMeeting m : records) {
            FocusMeetingVo vo = BeanUtil.copyProperties(m, FocusMeetingVo.class);
            PlanBrief plan = m.getPlanId() == null ? null : plans.get(m.getPlanId());
            if (plan != null) {
                vo.setPlanNo(plan.planNo());
                if (vo.getPlanVersion() == null) {
                    vo.setPlanVersion(plan.versionNo());
                }
            }
            ChildBrief child = m.getChildId() == null ? null : children.get(m.getChildId());
            if (child != null) {
                vo.setChildNo(child.childNo());
                vo.setChildName(child.name());
            }
            if (m.getHostUserId() != null) {
                vo.setHostName(users.get(m.getHostUserId()));
            }
            vo.setAttendees(parseAttendees(m.getAttendeesJson()));
            vos.add(vo);
        }
        return vos;
    }

    private Map<Long, PlanBrief> planBriefs(String tenantId, Set<Long> ids) {
        Map<Long, PlanBrief> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        String sql = "select id, plan_no, version_no from focus_iep_plan where tenant_id = ? and id in ("
            + placeholders(ids.size()) + ")";
        List<Object> params = new ArrayList<>();
        params.add(tenantId);
        params.addAll(ids);
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getLong("id"), new PlanBrief(rs.getString("plan_no"), rs.getInt("version_no")));
        }, params.toArray());
        return map;
    }

    private Map<Long, ChildBrief> childBriefs(String tenantId, Set<Long> ids) {
        Map<Long, ChildBrief> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        String sql = "select id, child_no, name from focus_child where tenant_id = ? and id in ("
            + placeholders(ids.size()) + ")";
        List<Object> params = new ArrayList<>();
        params.add(tenantId);
        params.addAll(ids);
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getLong("id"), new ChildBrief(rs.getString("child_no"), rs.getString("name")));
        }, params.toArray());
        return map;
    }

    private Map<Long, String> userNames(Set<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        String sql = "select user_id, nick_name from sys_user where user_id in (" + placeholders(ids.size()) + ")";
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getLong("user_id"), rs.getString("nick_name"));
        }, ids.toArray());
        return map;
    }

    private FocusTeamMeeting requireMeetingWithAccess(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("会议ID不能为空", 400);
        }
        FocusTeamMeeting meeting = baseMapper.selectOne(Wrappers.<FocusTeamMeeting>lambdaQuery()
            .eq(FocusTeamMeeting::getTenantId, tenantId)
            .eq(FocusTeamMeeting::getId, id));
        if (meeting == null) {
            throw new ServiceException("会议不存在", 404);
        }
        assertChildAccess(tenantId, meeting.getChildId());
        return meeting;
    }

    private FocusIepPlan requirePlanForBind(String tenantId, Long planId) {
        if (planId == null) {
            throw new ServiceException("计划ID不能为空", 400);
        }
        FocusIepPlan plan = planMapper.selectOne(Wrappers.<FocusIepPlan>lambdaQuery()
            .eq(FocusIepPlan::getTenantId, tenantId)
            .eq(FocusIepPlan::getId, planId));
        if (plan == null) {
            throw new ServiceException("计划不存在", 404);
        }
        assertChildAccess(tenantId, plan.getChildId());
        if (!"1".equals(plan.getIsCurrent()) || FocusConstants.PLAN_STATUS_REVISED.equals(plan.getStatus())) {
            throw new ServiceException("仅当前计划版本可关联团队会议", 40904);
        }
        return plan;
    }

    private void assertChildAccess(String tenantId, Long childId) {
        FocusChild child = childId == null ? null : childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId));
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        scopeService.assertAccess(child);
    }

    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> snapshot(FocusTeamMeeting m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("meetingNo", m.getMeetingNo());
        map.put("planId", m.getPlanId());
        map.put("planVersion", m.getPlanVersion());
        map.put("childId", m.getChildId());
        map.put("meetingTime", m.getMeetingTime());
        map.put("place", m.getPlace());
        map.put("hostUserId", m.getHostUserId());
        map.put("attendees", parseAttendees(m.getAttendeesJson()));
        map.put("guardianAttended", m.getGuardianAttended());
        map.put("minutes", m.getMinutes());
        map.put("decision", m.getDecision());
        map.put("attachmentIds", m.getAttachmentIds());
        map.put("status", m.getStatus());
        return map;
    }

    private void audit(String tenantId, String action, FocusTeamMeeting meeting,
                       Map<String, Object> before, Map<String, Object> after) {
        auditRecorder.record(tenantId, OBJ_TYPE, action, OBJ_TYPE, String.valueOf(meeting.getId()),
            StrUtil.subPre(StrUtil.blankToDefault(meeting.getMeetingNo(), ""), 100),
            before == null ? null : truncate(JSONUtil.toJsonStr(before)),
            after == null ? null : truncate(JSONUtil.toJsonStr(after)), "1", null);
    }

    private static String truncate(String json) {
        return json != null && json.length() > AUDIT_JSON_MAX ? json.substring(0, AUDIT_JSON_MAX) : json;
    }

    private static String placeholders(int n) {
        return String.join(",", Collections.nCopies(n, "?"));
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return t;
    }

    private static <T> TableDataInfo<T> emptyPage(PageQuery pq) {
        Page<T> page = new Page<>(pq.getPageNum(), pq.getPageSize(), 0);
        return TableDataInfo.build(page);
    }

    private record PlanBrief(String planNo, Integer versionNo) {
    }

    private record ChildBrief(String childNo, String name) {
    }
}