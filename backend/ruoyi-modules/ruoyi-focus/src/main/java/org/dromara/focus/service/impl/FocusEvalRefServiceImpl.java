package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusDataAccessLog;
import org.dromara.focus.domain.FocusDataShareGrant;
import org.dromara.focus.domain.FocusEvalReference;
import org.dromara.focus.domain.bo.FocusEvalRefBo;
import org.dromara.focus.domain.bo.FocusEvalRefCreateBo;
import org.dromara.focus.domain.bo.FocusEvalRefReassessmentBo;
import org.dromara.focus.domain.vo.FocusEvalReassessmentVo;
import org.dromara.focus.domain.vo.FocusEvalReferenceVo;
import org.dromara.focus.mapper.FocusDataAccessLogMapper;
import org.dromara.focus.mapper.FocusDataShareGrantMapper;
import org.dromara.focus.mapper.FocusEvalReferenceMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusEvalRefService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 评估复用引用（F19.4 / AC-39 / T28）。
 *
 * <p>接收机构在共享授权有效且已确认接收、范围包含评估（3）时，引用来源机构已完成评估生成不可变快照（ER 编号）；
 * 授权撤回 / 过期时引用自动失效（status=2）；可基于快照在接收机构新建 is_reassessment=1 的复评。</p>
 */
@Service
@RequiredArgsConstructor
public class FocusEvalRefServiceImpl implements IFocusEvalRefService {

    private static final String MODULE = "evalRef";
    private static final String OBJ_TYPE = "eval_ref";
    private static final String MASTER = FocusConstants.MASTER_TENANT;

    private final FocusEvalReferenceMapper refMapper;
    private final FocusDataShareGrantMapper grantMapper;
    private final FocusDataAccessLogMapper accessLogMapper;
    private final BizNoGenerator bizNoGenerator;
    private final AuditRecorder auditRecorder;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public TableDataInfo<FocusEvalReferenceVo> queryPageList(FocusEvalRefBo bo, PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        FocusEvalRefBo q = bo == null ? new FocusEvalRefBo() : bo;
        String cur = currentTenant();
        if (StrUtil.isBlank(cur)) {
            return emptyPage(pq);
        }
        LambdaQueryWrapper<FocusEvalReference> lqw = Wrappers.lambdaQuery();
        if (!MASTER.equals(cur)) {
            lqw.and(w -> w.eq(FocusEvalReference::getSourceTenantId, cur)
                .or().eq(FocusEvalReference::getToTenantId, cur));
        }
        lqw.like(StrUtil.isNotBlank(q.getRefNo()), FocusEvalReference::getRefNo, StrUtil.trim(q.getRefNo()))
            .eq(q.getGrantId() != null, FocusEvalReference::getGrantId, q.getGrantId())
            .eq(StrUtil.isNotBlank(q.getSourceTenantId()), FocusEvalReference::getSourceTenantId, q.getSourceTenantId())
            .eq(StrUtil.isNotBlank(q.getToTenantId()), FocusEvalReference::getToTenantId, q.getToTenantId())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusEvalReference::getStatus, q.getStatus())
            .eq(StrUtil.isNotBlank(q.getIsReassessment()), FocusEvalReference::getIsReassessment, q.getIsReassessment())
            .orderByDesc(FocusEvalReference::getCreateTime)
            .orderByDesc(FocusEvalReference::getId);
        Page<FocusEvalReference> page = refMapper.selectPage(pq.build(), lqw);
        List<FocusEvalReferenceVo> vos = page.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        Page<FocusEvalReferenceVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusEvalReferenceVo add(FocusEvalRefCreateBo bo) {
        if (bo == null) {
            throw new ServiceException("评估复用参数不能为空", 400);
        }
        String cur = currentTenant();
        FocusDataShareGrant grant = bo.getGrantId() == null ? null : grantMapper.selectById(bo.getGrantId());
        if (grant == null) {
            throw new ServiceException("共享授权不存在", 404);
        }
        if (!MASTER.equals(cur) && !Objects.equals(cur, grant.getToTenantId())) {
            throw new ServiceException("仅接收机构可在共享授权下引用评估", 403);
        }
        if (!"1".equals(grant.getStatus()) || grant.getReceiverConfirmedAt() == null
            || grant.getExpireAt() == null || !grant.getExpireAt().after(new java.util.Date())) {
            throw new ServiceException("共享授权未确认接收、已失效或已过期，不可读取评估数据", 400);
        }
        if (!scopes(grant.getScopesJson()).contains(FocusConstants.SHARE_SCOPE_ASSESSMENT)) {
            throw new ServiceException("共享范围不包含评估数据", 400);
        }
        Map<String, Object> assessment = loadAssessment(bo.getSourceAssessmentId());
        if (assessment == null) {
            throw new ServiceException("来源评估不存在", 400);
        }
        if (!Objects.equals(String.valueOf(assessment.get("tenant_id")), grant.getFromTenantId())
            || !Objects.equals(toLong(assessment.get("child_id")), grant.getChildId())) {
            throw new ServiceException("来源评估不属于该共享授权的机构与儿童", 400);
        }
        if (!"3".equals(String.valueOf(assessment.get("status")))) {
            throw new ServiceException("仅可引用已完成的评估", 400);
        }
        Long uid = currentUserId();
        FocusEvalReference r = new FocusEvalReference();
        r.setTenantId(MASTER);
        r.setRefNo(bizNoGenerator.nextEvalRefNo());
        r.setGrantId(grant.getId());
        r.setSourceTenantId(grant.getFromTenantId());
        r.setToTenantId(grant.getToTenantId());
        r.setSourceAssessmentId(bo.getSourceAssessmentId());
        r.setSourceAssessmentNo(String.valueOf(assessment.get("assessment_no")));
        Object ad = assessment.get("assess_date");
        r.setSourceDate(ad == null ? new java.util.Date() : Date.valueOf(String.valueOf(ad)));
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("assessmentNo", assessment.get("assessment_no"));
        snap.put("totalScore", assessment.get("total_score"));
        snap.put("assessDate", String.valueOf(ad));
        snap.put("sourceTenantId", grant.getFromTenantId());
        snap.put("scope", "immutable_snapshot");
        r.setSourceScoresJson(JSONUtil.toJsonStr(snap));
        r.setReferencedBy(uid);
        r.setReferencedAt(new java.util.Date());
        r.setPurpose(StrUtil.blankToDefault(StrUtil.trim(bo.getPurpose()), "跨机构评估复用"));
        r.setIsReassessment("0");
        r.setStatus("1");
        r.setDelFlag("0");
        refMapper.insert(r);
        writeAccess(grant, "3", "引用评估生成复用快照 " + r.getRefNo());
        audit(cur, "add", r, null, snapshot(r), "引用来源评估 " + r.getSourceAssessmentNo());
        return toVo(r);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusEvalReassessmentVo reassessment(Long id, FocusEvalRefReassessmentBo bo) {
        FocusEvalReference r = requireVisible(id);
        String cur = currentTenant();
        if (!Objects.equals(cur, r.getToTenantId())) {
            throw new ServiceException("仅接收机构可基于快照发起复评", 403);
        }
        if (!"1".equals(r.getStatus())) {
            throw new ServiceException("评估复用引用已失效，不可发起复评", 400);
        }
        FocusDataShareGrant grant = grantMapper.selectById(r.getGrantId());
        if (grant == null || !"1".equals(grant.getStatus()) || grant.getExpireAt() == null
            || !grant.getExpireAt().after(new java.util.Date())) {
            throw new ServiceException("共享授权已失效或已过期，不可发起复评", 400);
        }
        Long uid = currentUserId();
        String assessNo = bizNoGenerator.nextAssessmentNo();
        long newId = IdWorker.getId();
        Timestamp now = new Timestamp(System.currentTimeMillis());
        LocalDate today = LocalDate.now();
        jdbcTemplate.update(
            "insert into focus_assessment (id, tenant_id, assessment_no, child_id, assess_type, assess_date, assessor_id, "
                + "status, framework_version, data_source, is_reassessment, source_eval_ref_id, remark, del_flag, "
                + "create_by, create_time, update_time) values (?,?,?,?,?,?,?,?,?,?,?,?,?, '0', ?, ?, ?)",
            newId, cur, assessNo, grant.getChildId(), "1", Date.valueOf(today), uid == null ? 0L : uid,
            "0", "v1", "1", "1", r.getId(),
            StrUtil.subPre(StrUtil.blankToDefault(bo == null ? null : bo.getPurpose(), "基于评估复用快照发起复评"), 500),
            uid, now, now);
        String before = snapshot(r);
        r.setIsReassessment("1");
        r.setNewAssessmentId(newId);
        refMapper.updateById(r);
        writeAccess(grant, "3", "基于复用快照发起复评 " + assessNo);
        audit(cur, "reassessment", r, before, snapshot(r), "新建复评 " + assessNo);
        FocusEvalReassessmentVo v = new FocusEvalReassessmentVo();
        copyBase(toVo(r), v);
        v.setNewAssessmentId(newId);
        v.setNewAssessmentNo(assessNo);
        return v;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int invalidateByGrant(Long grantId) {
        return refMapper.update(null, Wrappers.<FocusEvalReference>lambdaUpdate()
            .eq(FocusEvalReference::getGrantId, grantId)
            .eq(FocusEvalReference::getStatus, "1")
            .set(FocusEvalReference::getStatus, "2")
            .set(FocusEvalReference::getUpdateTime, new java.util.Date()));
    }

    // ==================== 内部辅助 ====================

    private FocusEvalReference requireVisible(Long id) {
        FocusEvalReference r = id == null ? null : refMapper.selectById(id);
        if (r == null) {
            throw new ServiceException("评估复用记录不存在", 404);
        }
        String cur = currentTenant();
        if (!MASTER.equals(cur) && !Objects.equals(cur, r.getSourceTenantId()) && !Objects.equals(cur, r.getToTenantId())) {
            throw new ServiceException("无权访问该评估复用记录", 403);
        }
        return r;
    }

    private Map<String, Object> loadAssessment(Long assessmentId) {
        if (assessmentId == null) {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select tenant_id, assessment_no, child_id, status, total_score, assess_date "
                + "from focus_assessment where id = ? and del_flag = '0' limit 1", assessmentId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void writeAccess(FocusDataShareGrant grant, String scopeKey, String desc) {
        FocusDataAccessLog log = new FocusDataAccessLog();
        log.setId(IdWorker.getId());
        log.setTenantId(MASTER);
        log.setGrantId(grant.getId());
        log.setChildId(grant.getChildId());
        log.setToTenantId(grant.getToTenantId());
        log.setUserId(currentUserId());
        log.setScopeKey(scopeKey);
        log.setAccessTime(new java.util.Date());
        log.setAccessDesc(StrUtil.subPre(desc, 200));
        log.setDelFlag("0");
        log.setCreateBy(currentUserId());
        log.setCreateTime(new java.util.Date());
        accessLogMapper.insert(log);
    }

    private void audit(String tenantId, String action, FocusEvalReference r, String before, String after, String note) {
        auditRecorder.record(StrUtil.blankToDefault(tenantId, currentTenant()), MODULE, action, OBJ_TYPE,
            String.valueOf(r.getId()), r.getRefNo(), before, after, "1", null);
    }

    private String snapshot(FocusEvalReference r) {
        return "{\"status\":\"" + r.getStatus() + "\",\"isReassessment\":\"" + r.getIsReassessment()
            + "\",\"newAssessmentId\":" + (r.getNewAssessmentId() == null ? "null" : r.getNewAssessmentId())
            + ",\"sourceAssessmentId\":" + r.getSourceAssessmentId() + "}";
    }

    private FocusEvalReferenceVo toVo(FocusEvalReference r) {
        FocusEvalReferenceVo v = new FocusEvalReferenceVo();
        copyBase(r, v);
        return v;
    }

    private void copyBase(FocusEvalReference r, FocusEvalReferenceVo v) {
        v.setId(r.getId());
        v.setRefNo(r.getRefNo());
        v.setGrantId(r.getGrantId());
        v.setSourceTenantId(r.getSourceTenantId());
        v.setSourceTenantName(tenantName(r.getSourceTenantId()));
        v.setToTenantId(r.getToTenantId());
        v.setToTenantName(tenantName(r.getToTenantId()));
        v.setSourceAssessmentId(r.getSourceAssessmentId());
        v.setSourceAssessmentNo(r.getSourceAssessmentNo());
        v.setSourceDate(r.getSourceDate());
        v.setSourceScoresJson(r.getSourceScoresJson());
        v.setReferencedBy(r.getReferencedBy());
        v.setReferencedAt(r.getReferencedAt());
        v.setPurpose(r.getPurpose());
        v.setIsReassessment(r.getIsReassessment());
        v.setNewAssessmentId(r.getNewAssessmentId());
        v.setStatus(r.getStatus());
        v.setCreateTime(r.getCreateTime());
    }

    private void copyBase(FocusEvalReferenceVo s, FocusEvalReassessmentVo d) {
        d.setId(s.getId()); d.setRefNo(s.getRefNo()); d.setGrantId(s.getGrantId());
        d.setSourceTenantId(s.getSourceTenantId()); d.setSourceTenantName(s.getSourceTenantName());
        d.setToTenantId(s.getToTenantId()); d.setToTenantName(s.getToTenantName());
        d.setSourceAssessmentId(s.getSourceAssessmentId()); d.setSourceAssessmentNo(s.getSourceAssessmentNo());
        d.setSourceDate(s.getSourceDate()); d.setSourceScoresJson(s.getSourceScoresJson());
        d.setReferencedBy(s.getReferencedBy()); d.setReferencedAt(s.getReferencedAt());
        d.setPurpose(s.getPurpose()); d.setIsReassessment(s.getIsReassessment());
        d.setNewAssessmentId(s.getNewAssessmentId()); d.setStatus(s.getStatus()); d.setCreateTime(s.getCreateTime());
    }

    private static List<String> scopes(String json) {
        if (StrUtil.isBlank(json)) {
            return List.of();
        }
        try {
            return JSONUtil.parseArray(json).toList(String.class);
        } catch (Exception e) {
            return List.of();
        }
    }

    private static Long toLong(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(String.valueOf(v));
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

    private String tenantName(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            return null;
        }
        List<String> names = jdbcTemplate.queryForList(
            "select company_name from sys_tenant where tenant_id = ? limit 1", String.class, tenantId);
        return names.isEmpty() ? null : names.get(0);
    }

    private static <T> TableDataInfo<T> emptyPage(PageQuery pq) {
        Page<T> page = new Page<>(pq.getPageNum() == null ? 1 : pq.getPageNum(),
            pq.getPageSize() == null ? 10 : pq.getPageSize(), 0);
        page.setRecords(new ArrayList<>());
        return TableDataInfo.build(page);
    }
}
