package org.dromara.focus.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusCrossOrgReferral;
import org.dromara.focus.domain.FocusReferralEvent;
import org.dromara.focus.domain.bo.FocusReferralLoopActionBo;
import org.dromara.focus.domain.bo.FocusReferralLoopBo;
import org.dromara.focus.domain.bo.FocusReferralLoopCreateBo;
import org.dromara.focus.domain.event.ReferralClosedEvent;
import org.dromara.focus.domain.vo.FocusReferralEventVo;
import org.dromara.focus.domain.vo.FocusReferralLoopDetailVo;
import org.dromara.focus.domain.vo.FocusReferralLoopTimelineVo;
import org.dromara.focus.domain.vo.FocusReferralLoopVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusCrossOrgReferralMapper;
import org.dromara.focus.mapper.FocusReferralEventMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusReferralLoopService;
import org.dromara.system.service.ISysConfigService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 跨机构转介闭环服务（F19.3 / T27）。
 *
 * <p>七态：0 草稿 → 1 待家长确认 → 2 待接收 → 3 已接案 → 4 服务中 → 5 已完成；
 * 1/2 可转 6 已关闭（家长拒绝 / 接收拒收 / 超时过期 / 发起方撤回 / 手动关闭）。
 * 表为 tenant.excludes，全部查询显式按 from_tenant_id / to_tenant_id 校验可见性，
 * 每步迁移写 focus_referral_event 与审计，家长确认时创建平台级共享授权（SG）。</p>
 *
 * @author aiep-focus
 */
@Service
@RequiredArgsConstructor
public class FocusReferralLoopServiceImpl implements IFocusReferralLoopService {

    private static final String MODULE = "referralLoop";
    private static final String OBJ_TYPE = "referral_loop";
    private static final String MASTER = FocusConstants.MASTER_TENANT;
    private static final List<String> SOURCE_TYPES = List.of("1", "2", "3");
    private static final List<String> SHARE_SCOPES = List.of("1", "2", "3", "4");
    private static final List<String> CLOSE_TYPES = List.of("1", "2", "3", "4", "5");

    private final FocusCrossOrgReferralMapper referralMapper;
    private final FocusReferralEventMapper eventMapper;
    private final FocusChildMapper childMapper;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;
    private final ISysConfigService sysConfigService;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher eventPublisher;

    // ==================== 查询 ====================

    @Override
    public TableDataInfo<FocusReferralLoopVo> queryPageList(FocusReferralLoopBo bo, PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        FocusReferralLoopBo q = bo == null ? new FocusReferralLoopBo() : bo;
        String cur = currentTenant();
        if (StrUtil.isBlank(cur)) {
            return emptyPage(pq);
        }
        LambdaQueryWrapper<FocusCrossOrgReferral> lqw = Wrappers.lambdaQuery();
        if (!MASTER.equals(cur)) {
            lqw.and(w -> w.eq(FocusCrossOrgReferral::getFromTenantId, cur)
                .or().eq(FocusCrossOrgReferral::getToTenantId, cur));
            if ("out".equals(q.getDirection())) {
                lqw.eq(FocusCrossOrgReferral::getFromTenantId, cur);
            } else if ("in".equals(q.getDirection())) {
                lqw.eq(FocusCrossOrgReferral::getToTenantId, cur);
            }
        }
        lqw.like(StrUtil.isNotBlank(q.getReferralNo()), FocusCrossOrgReferral::getReferralNo, StrUtil.trim(q.getReferralNo()))
            .eq(q.getChildId() != null, FocusCrossOrgReferral::getChildId, q.getChildId())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusCrossOrgReferral::getStatus, q.getStatus())
            .eq(StrUtil.isNotBlank(q.getSourceType()), FocusCrossOrgReferral::getSourceType, q.getSourceType())
            .eq(StrUtil.isNotBlank(q.getToTenantId()), FocusCrossOrgReferral::getToTenantId, StrUtil.trim(q.getToTenantId()))
            .orderByDesc(FocusCrossOrgReferral::getCreateTime)
            .orderByDesc(FocusCrossOrgReferral::getId);
        Page<FocusCrossOrgReferral> page = referralMapper.selectPage(pq.build(), lqw);
        List<FocusReferralLoopVo> vos = page.getRecords().stream()
            .map(r -> toVo(r, cur, null))
            .collect(Collectors.toList());
        Page<FocusReferralLoopVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusReferralLoopDetailVo queryDetail(Long id) {
        FocusCrossOrgReferral ref = requireVisible(id);
        String cur = currentTenant();
        FocusReferralLoopDetailVo vo = new FocusReferralLoopDetailVo();
        copyBase(toVo(ref, cur, null), vo);
        List<FocusReferralEvent> events = eventMapper.selectList(Wrappers.<FocusReferralEvent>lambdaQuery()
            .eq(FocusReferralEvent::getReferralId, id)
            .orderByAsc(FocusReferralEvent::getCreateTime)
            .orderByAsc(FocusReferralEvent::getId));
        Map<Long, String> names = new HashMap<>();
        for (FocusReferralEvent e : events) {
            if (e.getOperatorId() != null && !names.containsKey(e.getOperatorId())) {
                names.put(e.getOperatorId(), userName(e.getOperatorId()));
            }
        }
        vo.setEvents(events.stream().map(e -> {
            FocusReferralEventVo ev = new FocusReferralEventVo();
            ev.setId(e.getId());
            ev.setReferralId(e.getReferralId());
            ev.setAction(e.getAction());
            ev.setOperatorId(e.getOperatorId());
            ev.setOperatorName(e.getOperatorId() == null ? null : names.get(e.getOperatorId()));
            ev.setNote(e.getNote());
            ev.setCreateTime(e.getCreateTime());
            return ev;
        }).collect(Collectors.toList()));
        return vo;
    }

    // ==================== 状态迁移 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo create(FocusReferralLoopCreateBo bo) {
        if (bo == null) {
            throw new ServiceException("转介参数不能为空", 400);
        }
        String cur = currentTenant();
        if (StrUtil.isBlank(cur) || MASTER.equals(cur)) {
            throw new ServiceException("仅机构租户可创建转介", 400);
        }
        String toTenant = StrUtil.trimToNull(bo.getToTenantId());
        if (toTenant == null) {
            throw new ServiceException("接收机构不能为空", 400);
        }
        if (toTenant.equals(cur)) {
            throw new ServiceException("接收机构不能为当前机构", 400);
        }
        Integer tenantCnt = jdbcTemplate.queryForObject(
            "select count(*) from sys_tenant where tenant_id = ? and del_flag = '0'", Integer.class, toTenant);
        if (tenantCnt == null || tenantCnt == 0) {
            throw new ServiceException("接收机构不存在", 400);
        }
        FocusChild child = loadChild(cur, bo.getChildId());
        if (child == null) {
            throw new ServiceException("儿童档案不存在", 400);
        }
        String sourceType = StrUtil.blankToDefault(bo.getSourceType(), FocusConstants.REF_SOURCE_ORG);
        if (!SOURCE_TYPES.contains(sourceType)) {
            throw new ServiceException("转介来源不合法", 400);
        }
        String shareScope = StrUtil.blankToDefault(bo.getShareScope(), FocusConstants.SHARE_SCOPE_SUMMARY);
        if (!SHARE_SCOPES.contains(shareScope)) {
            throw new ServiceException("共享范围不合法（1报告摘要/2报告全文/3评估/4计划）", 400);
        }
        int maxDays = FocusConstants.REF_SOURCE_SCREEN.equals(sourceType) ? 90 : 30;
        int shareDays = bo.getShareDays() == null ? 30 : bo.getShareDays();
        if (shareDays < 1 || shareDays > maxDays) {
            throw new ServiceException("共享期限须为 1–" + maxDays + " 天", 400);
        }
        if (bo.getSourceScreenId() != null) {
            Integer active = jdbcTemplate.queryForObject(
                "select count(*) from focus_cross_org_referral where del_flag = '0' and source_screen_id = ? and status <> '6'",
                Integer.class, bo.getSourceScreenId());
            if (active != null && active > 0) {
                throw new ServiceException("同一筛查记录已存在有效转介单", 400);
            }
        }
        FocusCrossOrgReferral ref = new FocusCrossOrgReferral();
        ref.setTenantId(cur);
        ref.setReferralNo(bizNoGenerator.nextReferralLoopNo());
        ref.setChildId(bo.getChildId());
        ref.setGlobalId(child.getGlId());
        ref.setFromTenantId(cur);
        ref.setToTenantId(toTenant);
        ref.setSourceType(sourceType);
        ref.setSourceScreenId(bo.getSourceScreenId());
        ref.setSourceReferralId(bo.getSourceReferralId());
        ref.setShareScope(shareScope);
        ref.setShareDays(shareDays);
        ref.setPurpose(StrUtil.trim(bo.getPurpose()));
        ref.setStatus(FocusConstants.REF_LOOP_DRAFT);
        ref.setDelFlag("0");
        referralMapper.insert(ref);
        appendEvent(ref, "draft", "创建转介草稿");
        audit(cur, "add", ref.getId(), ref.getReferralNo(), null, snapshot(ref), "1", null);
        return timeline(ref, "draft");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo submit(Long id, String note) {
        FocusCrossOrgReferral ref = requireFrom(id);
        if (!FocusConstants.REF_LOOP_DRAFT.equals(ref.getStatus())) {
            throw new ServiceException("仅草稿状态可提交家长确认", 400);
        }
        Date now = new Date();
        Date expireAt = plusDays(now, expireDays());
        ref.setStatus(FocusConstants.REF_LOOP_WAIT_PARENT);
        ref.setExpireAt(expireAt);
        ref.setRemindAt(minusHours(expireAt, FocusConstants.REFERRAL_REMIND_HOURS));
        ref.setRemindSentAt(null);
        referralMapper.updateById(ref);
        String memo = StrUtil.blankToDefault(StrUtil.trim(note), "提交家长确认，有效期内待确认");
        appendEvent(ref, "submit", memo);
        audit(currentTenant(), "submit", id, ref.getReferralNo(), null, snapshot(ref), "1", null);
        return timeline(ref, "submit");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo confirmParent(Long id, String note) {
        FocusCrossOrgReferral ref = requireFrom(id);
        if (!FocusConstants.REF_LOOP_WAIT_PARENT.equals(ref.getStatus())) {
            throw new ServiceException("仅待家长确认状态可确认", 400);
        }
        FocusChild child = loadChild(ref.getFromTenantId(), ref.getChildId());
        Long operatorId = currentUserId();
        Long guardianId = child == null ? null : child.getPrimaryGuardianId();
        if (guardianId == null) {
            guardianId = operatorId == null ? 0L : operatorId;
        }
        Instant nowInstant = Instant.now();
        Date now = Date.from(nowInstant);
        String scope = StrUtil.blankToDefault(ref.getShareScope(), FocusConstants.SHARE_SCOPE_SUMMARY);
        int shareDays = ref.getShareDays() == null || ref.getShareDays() < 1 ? 30 : ref.getShareDays();
        Date grantExpireAt = Date.from(nowInstant.plus(shareDays, ChronoUnit.DAYS));
        Long grantId = createShareGrant(ref, guardianId, scope, shareDays, now, grantExpireAt);
        ref.setGrantId(grantId);
        ref.setParentGuardianId(guardianId);
        ref.setParentConfirmedAt(now);
        ref.setStatus(FocusConstants.REF_LOOP_WAIT_RECEIVE);
        Date expireAt = plusDays(now, expireDays());
        ref.setExpireAt(expireAt);
        ref.setRemindAt(minusHours(expireAt, FocusConstants.REFERRAL_REMIND_HOURS));
        ref.setRemindSentAt(null);
        referralMapper.updateById(ref);
        appendEvent(ref, "confirm", StrUtil.blankToDefault(StrUtil.trim(note), "家长确认转介并生成共享授权"));
        audit(currentTenant(), "confirm", id, ref.getReferralNo(), null, snapshot(ref), "1", null);
        return timeline(ref, "confirm");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo withdraw(Long id, String reason) {
        FocusCrossOrgReferral ref = requireFrom(id);
        if (!FocusConstants.REF_LOOP_WAIT_PARENT.equals(ref.getStatus())) {
            throw new ServiceException("仅待家长确认状态可撤回", 400);
        }
        String memo = StrUtil.trim(reason);
        if (StrUtil.isBlank(memo)) {
            throw new ServiceException("撤回原因不能为空", 400);
        }
        closeReferral(ref, FocusConstants.REF_CLOSE_WITHDRAW, memo, "withdraw", "发起方撤回：" + memo);
        return timeline(ref, "withdraw");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo resend(Long id, String note) {
        FocusCrossOrgReferral old = requireFrom(id);
        if (!FocusConstants.REF_LOOP_CLOSED.equals(old.getStatus())) {
            throw new ServiceException("仅已关闭的转介单可重发新单", 400);
        }
        if (old.getSourceScreenId() != null) {
            Integer active = jdbcTemplate.queryForObject(
                "select count(*) from focus_cross_org_referral where del_flag = '0' and source_screen_id = ? and status <> '6' and id <> ?",
                Integer.class, old.getSourceScreenId(), old.getId());
            if (active != null && active > 0) {
                throw new ServiceException("同一筛查记录已存在有效转介单", 400);
            }
        }
        FocusCrossOrgReferral ref = new FocusCrossOrgReferral();
        ref.setTenantId(old.getFromTenantId());
        ref.setReferralNo(bizNoGenerator.nextReferralLoopNo());
        ref.setChildId(old.getChildId());
        ref.setGlobalId(old.getGlobalId());
        ref.setFromTenantId(old.getFromTenantId());
        ref.setToTenantId(old.getToTenantId());
        ref.setSourceType(old.getSourceType());
        ref.setSourceScreenId(old.getSourceScreenId());
        ref.setSourceReferralId(old.getSourceReferralId());
        ref.setShareScope(old.getShareScope());
        ref.setShareDays(old.getShareDays());
        ref.setPurpose(old.getPurpose());
        ref.setStatus(FocusConstants.REF_LOOP_DRAFT);
        ref.setParentReferralId(old.getId());
        ref.setDelFlag("0");
        referralMapper.insert(ref);
        appendEvent(ref, "resend", StrUtil.blankToDefault(StrUtil.trim(note), "由 " + old.getReferralNo() + " 重发新单"));
        audit(currentTenant(), "resend", ref.getId(), ref.getReferralNo(), snapshot(old), snapshot(ref), "1", null);
        FocusReferralLoopTimelineVo vo = timeline(ref, "resend");
        vo.setNewReferralId(ref.getId());
        vo.setNewReferralNo(ref.getReferralNo());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo accept(Long id, String note) {
        FocusCrossOrgReferral ref = requireTo(id);
        if (!FocusConstants.REF_LOOP_WAIT_RECEIVE.equals(ref.getStatus())) {
            throw new ServiceException("仅待接收状态可接案", 400);
        }
        Long uid = currentUserId();
        ref.setStatus(FocusConstants.REF_LOOP_ACCEPTED);
        ref.setAcceptedBy(uid);
        ref.setAcceptedAt(new Date());
        referralMapper.updateById(ref);
        appendEvent(ref, "accept", StrUtil.blankToDefault(StrUtil.trim(note), "接收方接案"));
        audit(currentTenant(), "accept", id, ref.getReferralNo(), null, snapshot(ref), "1", null);
        return timeline(ref, "accept");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo reject(Long id, String reason) {
        FocusCrossOrgReferral ref = requireTo(id);
        if (!FocusConstants.REF_LOOP_WAIT_RECEIVE.equals(ref.getStatus())) {
            throw new ServiceException("仅待接收状态可拒收", 400);
        }
        String memo = StrUtil.trim(reason);
        if (StrUtil.isBlank(memo)) {
            throw new ServiceException("拒收原因不能为空", 400);
        }
        ref.setRejectReason(memo);
        closeReferral(ref, FocusConstants.REF_CLOSE_RECEIVER, memo, "reject", "接收方拒收：" + memo);
        return timeline(ref, "reject");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo start(Long id, String note) {
        FocusCrossOrgReferral ref = requireTo(id);
        if (!FocusConstants.REF_LOOP_ACCEPTED.equals(ref.getStatus())) {
            throw new ServiceException("仅已接案状态可开始服务", 400);
        }
        ref.setStatus(FocusConstants.REF_LOOP_SERVING);
        ref.setServiceStartedAt(new Date());
        referralMapper.updateById(ref);
        appendEvent(ref, "start", StrUtil.blankToDefault(StrUtil.trim(note), "开始服务"));
        audit(currentTenant(), "start", id, ref.getReferralNo(), null, snapshot(ref), "1", null);
        return timeline(ref, "start");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo complete(Long id, String note) {
        FocusCrossOrgReferral ref = requireTo(id);
        if (!FocusConstants.REF_LOOP_SERVING.equals(ref.getStatus())) {
            throw new ServiceException("仅服务中状态可完成", 400);
        }
        ref.setStatus(FocusConstants.REF_LOOP_COMPLETED);
        ref.setFinishedAt(new Date());
        referralMapper.updateById(ref);
        appendEvent(ref, "complete", StrUtil.blankToDefault(StrUtil.trim(note), "完成服务"));
        audit(currentTenant(), "complete", id, ref.getReferralNo(), null, snapshot(ref), "1", null);
        return timeline(ref, "complete");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusReferralLoopTimelineVo close(Long id, FocusReferralLoopActionBo bo) {
        FocusCrossOrgReferral ref = requireVisible(id);
        String st = ref.getStatus();
        if (FocusConstants.REF_LOOP_COMPLETED.equals(st) || FocusConstants.REF_LOOP_CLOSED.equals(st)) {
            throw new ServiceException("已完成或已关闭的转介单不可关闭", 400);
        }
        String closeType = bo == null ? null : StrUtil.trim(bo.getCloseType());
        if (!CLOSE_TYPES.contains(closeType)) {
            throw new ServiceException("关闭类型不合法（1–5）", 400);
        }
        String reason = bo == null ? null : StrUtil.trim(bo.getReason());
        if (StrUtil.isBlank(reason)) {
            throw new ServiceException("关闭原因不能为空", 400);
        }
        closeReferral(ref, closeType, reason, "close", "手动关闭：" + reason);
        return timeline(ref, "close");
    }

    // ==================== 定时扫描 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int expireOverdue() {
        Date now = new Date();
        List<FocusCrossOrgReferral> remindList = referralMapper.selectList(Wrappers.<FocusCrossOrgReferral>lambdaQuery()
            .in(FocusCrossOrgReferral::getStatus, FocusConstants.REF_LOOP_WAIT_PARENT, FocusConstants.REF_LOOP_WAIT_RECEIVE)
            .isNull(FocusCrossOrgReferral::getRemindSentAt)
            .isNotNull(FocusCrossOrgReferral::getRemindAt)
            .le(FocusCrossOrgReferral::getRemindAt, now));
        for (FocusCrossOrgReferral ref : remindList) {
            ref.setRemindSentAt(now);
            referralMapper.updateById(ref);
            audit(ref.getFromTenantId(), "remind", ref.getId(), ref.getReferralNo(), null, snapshot(ref), "1", null);
        }
        List<FocusCrossOrgReferral> expiredList = referralMapper.selectList(Wrappers.<FocusCrossOrgReferral>lambdaQuery()
            .in(FocusCrossOrgReferral::getStatus, FocusConstants.REF_LOOP_WAIT_PARENT, FocusConstants.REF_LOOP_WAIT_RECEIVE)
            .isNotNull(FocusCrossOrgReferral::getExpireAt)
            .le(FocusCrossOrgReferral::getExpireAt, now));
        for (FocusCrossOrgReferral ref : expiredList) {
            closeReferral(ref, FocusConstants.REF_CLOSE_EXPIRE, "超时过期", "expire", "超时自动关闭（" + expireDays() + " 天）");
        }
        return expiredList.size();
    }

    // ==================== 内部辅助 ====================

    private void closeReferral(FocusCrossOrgReferral ref, String closeType, String reason, String action, String eventNote) {
        String before = snapshot(ref);
        ref.setStatus(FocusConstants.REF_LOOP_CLOSED);
        ref.setCloseType(closeType);
        ref.setCloseReason(reason);
        referralMapper.updateById(ref);
        appendEvent(ref, action, eventNote);
        audit(currentTenant(), action, ref.getId(), ref.getReferralNo(), before, snapshot(ref), "1", null);
        eventPublisher.publishEvent(new ReferralClosedEvent(ref.getId(), ref.getReferralNo(), ref.getFromTenantId(),
            ref.getToTenantId(), closeType, reason));
    }

    private Long createShareGrant(FocusCrossOrgReferral ref, Long guardianId, String scope, int shareDays,
                                  Date start, Date expireAt) {
        String grantNo = bizNoGenerator.nextShareGrantNo();
        String scopesJson = cn.hutool.json.JSONUtil.toJsonStr(List.of(scope));
        long grantId = com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
        String sql = "insert into focus_data_share_grant (id, tenant_id, grant_no, child_id, global_id, from_tenant_id, to_tenant_id, "
            + "source_referral_id, scopes_json, share_days, start_time, expire_at, purpose, status, parent_guardian_id, "
            + "receiver_confirmed_by, receiver_confirmed_at, renew_count, del_flag, create_by, create_time, update_time) "
            + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '1', ?, null, null, 0, '0', ?, ?, ?)";
        Long uid = currentUserId();
        Timestamp ts = new Timestamp(System.currentTimeMillis());
        jdbcTemplate.update(sql, grantId, MASTER, grantNo, ref.getChildId(), ref.getGlobalId(),
            ref.getFromTenantId(), ref.getToTenantId(), ref.getId(), scopesJson, shareDays,
            new Timestamp(start.getTime()), new Timestamp(expireAt.getTime()), ref.getPurpose(), guardianId,
            uid, ts, ts);
        return grantId;
    }

    private void appendEvent(FocusCrossOrgReferral ref, String action, String note) {
        FocusReferralEvent ev = new FocusReferralEvent();
        ev.setTenantId(ref.getFromTenantId());
        ev.setReferralId(ref.getId());
        ev.setAction(action);
        ev.setOperatorId(currentUserId());
        ev.setNote(StrUtil.subPre(note, 500));
        ev.setDelFlag("0");
        eventMapper.insert(ev);
    }

    private void audit(String tenantId, String action, Long id, String no, String before, String after,
                       String result, String errorMsg) {
        auditRecorder.record(StrUtil.blankToDefault(tenantId, currentTenant()), MODULE, action, OBJ_TYPE,
            String.valueOf(id), no, before, after, result, errorMsg);
    }

    private String snapshot(FocusCrossOrgReferral r) {
        return "{\"status\":\"" + r.getStatus() + "\",\"closeType\":\"" + StrUtil.nullToEmpty(r.getCloseType())
            + "\",\"shareScope\":\"" + StrUtil.nullToEmpty(r.getShareScope()) + "\",\"shareDays\":" + r.getShareDays()
            + ",\"grantId\":" + (r.getGrantId() == null ? "null" : r.getGrantId()) + "}";
    }

    private FocusReferralLoopTimelineVo timeline(FocusCrossOrgReferral ref, String action) {
        FocusReferralLoopTimelineVo vo = new FocusReferralLoopTimelineVo();
        vo.setId(ref.getId());
        vo.setReferralNo(ref.getReferralNo());
        vo.setStatus(ref.getStatus());
        vo.setAction(action);
        vo.setExpireAt(ref.getExpireAt());
        vo.setRemindAt(ref.getRemindAt());
        vo.setGrantId(ref.getGrantId());
        return vo;
    }

    private FocusCrossOrgReferral requireVisible(Long id) {
        FocusCrossOrgReferral ref = id == null ? null : referralMapper.selectById(id);
        if (ref == null) {
            throw new ServiceException("转介单不存在", 404);
        }
        String cur = currentTenant();
        if (!MASTER.equals(cur) && !Objects.equals(cur, ref.getFromTenantId()) && !Objects.equals(cur, ref.getToTenantId())) {
            throw new ServiceException("无权访问该转介单", 403);
        }
        return ref;
    }

    private FocusCrossOrgReferral requireFrom(Long id) {
        FocusCrossOrgReferral ref = requireVisible(id);
        String cur = currentTenant();
        if (!MASTER.equals(cur) && !Objects.equals(cur, ref.getFromTenantId())) {
            throw new ServiceException("仅发起机构可执行该操作", 403);
        }
        return ref;
    }

    private FocusCrossOrgReferral requireTo(Long id) {
        FocusCrossOrgReferral ref = requireVisible(id);
        String cur = currentTenant();
        if (!MASTER.equals(cur) && !Objects.equals(cur, ref.getToTenantId())) {
            throw new ServiceException("仅接收机构可执行该操作", 403);
        }
        return ref;
    }

    private FocusChild loadChild(String tenantId, Long childId) {
        if (childId == null) {
            return null;
        }
        return TenantHelper.dynamic(tenantId, () -> childMapper.selectById(childId));
    }

    private String currentTenant() {
        try {
            return TenantHelper.getTenantId();
        } catch (Exception e) {
            return null;
        }
    }

    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private String userName(Long userId) {
        try {
            List<String> names = jdbcTemplate.queryForList(
                "select coalesce(nullif(nick_name, ''), user_name) from sys_user where user_id = ? limit 1",
                String.class, userId);
            return names.isEmpty() ? null : names.get(0);
        } catch (Exception e) {
            return null;
        }
    }

    private int expireDays() {
        try {
            String v = sysConfigService.selectConfigByKey(FocusConstants.CONFIG_REFERRAL_EXPIRE_DAYS);
            if (StrUtil.isNotBlank(v)) {
                int n = Integer.parseInt(v.trim());
                if (n >= 1 && n <= 30) {
                    return n;
                }
            }
        } catch (Exception ignored) {
            // 回退默认 7 天
        }
        return FocusConstants.DEFAULT_REFERRAL_EXPIRE_DAYS;
    }

    private static Date plusDays(Date base, int days) {
        return Date.from(base.toInstant().plus(days, ChronoUnit.DAYS));
    }

    private static Date minusHours(Date base, int hours) {
        return Date.from(base.toInstant().minus(hours, ChronoUnit.HOURS));
    }

    private FocusReferralLoopVo toVo(FocusCrossOrgReferral r, String cur, List<FocusReferralEventVo> events) {
        FocusReferralLoopVo vo = new FocusReferralLoopVo();
        vo.setId(r.getId());
        vo.setReferralNo(r.getReferralNo());
        vo.setChildId(r.getChildId());
        FocusChild child = loadChild(r.getFromTenantId(), r.getChildId());
        vo.setChildName(child == null ? null : maskName(child.getName()));
        vo.setGlobalId(r.getGlobalId());
        vo.setFromTenantId(r.getFromTenantId());
        vo.setFromTenantName(tenantName(r.getFromTenantId()));
        vo.setToTenantId(r.getToTenantId());
        vo.setToTenantName(tenantName(r.getToTenantId()));
        vo.setDirection(Objects.equals(cur, r.getFromTenantId()) ? "out" : "in");
        vo.setSourceType(r.getSourceType());
        vo.setSourceScreenId(r.getSourceScreenId());
        vo.setSourceReferralId(r.getSourceReferralId());
        vo.setShareScope(r.getShareScope());
        vo.setShareDays(r.getShareDays());
        vo.setPurpose(r.getPurpose());
        vo.setStatus(r.getStatus());
        vo.setCloseType(r.getCloseType());
        vo.setCloseReason(r.getCloseReason());
        vo.setExpireAt(r.getExpireAt());
        vo.setRemindAt(r.getRemindAt());
        vo.setRemindSentAt(r.getRemindSentAt());
        vo.setParentGuardianId(r.getParentGuardianId());
        vo.setParentConfirmedAt(r.getParentConfirmedAt());
        vo.setRejectReason(r.getRejectReason());
        vo.setAcceptedBy(r.getAcceptedBy());
        vo.setAcceptedAt(r.getAcceptedAt());
        vo.setServiceStartedAt(r.getServiceStartedAt());
        vo.setFinishedAt(r.getFinishedAt());
        vo.setGrantId(r.getGrantId());
        vo.setParentReferralId(r.getParentReferralId());
        vo.setCreateTime(r.getCreateTime());
        vo.setUpdateTime(r.getUpdateTime());
        return vo;
    }

    private void copyBase(FocusReferralLoopVo src, FocusReferralLoopDetailVo dst) {
        dst.setId(src.getId());
        dst.setReferralNo(src.getReferralNo());
        dst.setChildId(src.getChildId());
        dst.setChildName(src.getChildName());
        dst.setGlobalId(src.getGlobalId());
        dst.setFromTenantId(src.getFromTenantId());
        dst.setFromTenantName(src.getFromTenantName());
        dst.setToTenantId(src.getToTenantId());
        dst.setToTenantName(src.getToTenantName());
        dst.setDirection(src.getDirection());
        dst.setSourceType(src.getSourceType());
        dst.setSourceScreenId(src.getSourceScreenId());
        dst.setSourceReferralId(src.getSourceReferralId());
        dst.setShareScope(src.getShareScope());
        dst.setShareDays(src.getShareDays());
        dst.setPurpose(src.getPurpose());
        dst.setStatus(src.getStatus());
        dst.setCloseType(src.getCloseType());
        dst.setCloseReason(src.getCloseReason());
        dst.setExpireAt(src.getExpireAt());
        dst.setRemindAt(src.getRemindAt());
        dst.setRemindSentAt(src.getRemindSentAt());
        dst.setParentGuardianId(src.getParentGuardianId());
        dst.setParentConfirmedAt(src.getParentConfirmedAt());
        dst.setRejectReason(src.getRejectReason());
        dst.setAcceptedBy(src.getAcceptedBy());
        dst.setAcceptedAt(src.getAcceptedAt());
        dst.setServiceStartedAt(src.getServiceStartedAt());
        dst.setFinishedAt(src.getFinishedAt());
        dst.setGrantId(src.getGrantId());
        dst.setParentReferralId(src.getParentReferralId());
        dst.setCreateTime(src.getCreateTime());
        dst.setUpdateTime(src.getUpdateTime());
    }

    private String tenantName(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            return null;
        }
        List<String> names = jdbcTemplate.queryForList(
            "select company_name from sys_tenant where tenant_id = ? limit 1", String.class, tenantId);
        return names.isEmpty() ? null : names.get(0);
    }

    private static String maskName(String name) {
        String v = StrUtil.trimToNull(name);
        if (v == null) {
            return null;
        }
        return v.length() <= 1 ? "*" : v.charAt(0) + "**";
    }

    private static <T> TableDataInfo<T> emptyPage(PageQuery pq) {
        Page<T> page = new Page<>(pq.getPageNum() == null ? 1 : pq.getPageNum(),
            pq.getPageSize() == null ? 10 : pq.getPageSize(), 0);
        page.setRecords(new ArrayList<>());
        return TableDataInfo.build(page);
    }
}