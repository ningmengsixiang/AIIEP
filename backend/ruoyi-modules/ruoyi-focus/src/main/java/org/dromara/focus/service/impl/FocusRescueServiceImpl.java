package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusRescueRecord;
import org.dromara.focus.domain.bo.FocusRescueAuditBo;
import org.dromara.focus.domain.bo.FocusRescueRecordBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusRescueRecordVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusRescueRecordMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusRescueService;
import org.dromara.system.service.ISysConfigService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 救助对象服务实现（F9.1 / F9.5 / F2.3 联动 / T23）。
 *
 * <p>状态机：0 待申请 → 1 审核中 → 2 已备案 → 3 服务中 → 4 待结算 → 5 已结算；
 * 有效期结束自动置 6 已到期，7 已作废预留。新增默认进入 1 审核中，审核退回置 0 待申请。</p>
 *
 * @author aiep-focus
 */
@Service
@RequiredArgsConstructor
public class FocusRescueServiceImpl implements IFocusRescueService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final Set<String> TYPES = Set.of(
        FocusConstants.RESCUE_TYPE_0_6_CENTER, FocusConstants.RESCUE_TYPE_7_PLUS_COMMUNITY,
        FocusConstants.RESCUE_TYPE_7_PLUS_CENTER, FocusConstants.RESCUE_TYPE_VISION);
    private static final Set<String> STATUSES = Set.of("0", "1", "2", "3", "4", "5", "6", "7");
    private static final Set<String> EDITABLE = Set.of("0", "1", "2", "3", "6");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final FocusRescueRecordMapper rescueMapper;
    private final FocusChildMapper childMapper;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;
    private final ISysConfigService sysConfigService;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public TableDataInfo<FocusRescueRecordVo> queryPageList(FocusRescueRecordBo bo, PageQuery pageQuery) {
        FocusRescueRecordBo q = bo == null ? new FocusRescueRecordBo() : bo;
        String tenantId = tenantId();
        refreshExpired(tenantId);
        PageQuery pq = pageQuery == null ? new PageQuery(1, 10) : pageQuery;
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pq);
        }
        List<Long> childFilter = null;
        if (q.getChildId() != null) {
            childFilter = new ArrayList<>();
            childFilter.add(q.getChildId());
        }
        if (StrUtil.isNotBlank(q.getChildName())) {
            List<FocusChild> children = childMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
                .select(FocusChild::getId)
                .like(FocusChild::getName, q.getChildName().trim()));
            Set<Long> ids = children.stream().map(FocusChild::getId).collect(Collectors.toSet());
            if (ids.isEmpty()) {
                return emptyPage(pq);
            }
            if (childFilter == null) {
                childFilter = new ArrayList<>(ids);
            } else {
                childFilter.retainAll(ids);
            }
        }
        if (visible != null) {
            if (childFilter == null) {
                childFilter = new ArrayList<>(visible);
            } else {
                childFilter.retainAll(visible);
            }
        }
        if (childFilter != null && childFilter.isEmpty()) {
            return emptyPage(pq);
        }
        LambdaQueryWrapper<FocusRescueRecord> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusRescueRecord::getTenantId, tenantId)
            .in(childFilter != null, FocusRescueRecord::getChildId, childFilter)
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusRescueRecord::getStatus, q.getStatus())
            .eq(StrUtil.isNotBlank(q.getRescueType()), FocusRescueRecord::getRescueType, q.getRescueType())
            .like(StrUtil.isNotBlank(q.getRescueNo()), FocusRescueRecord::getRescueNo, StrUtil.trim(q.getRescueNo()))
            .like(StrUtil.isNotBlank(q.getApplyNo()), FocusRescueRecord::getApplyNo, StrUtil.trim(q.getApplyNo()))
            .and(StrUtil.isNotBlank(q.getChildName()), w -> w.isNotNull(FocusRescueRecord::getId))
            .orderByDesc(FocusRescueRecord::getCreateTime)
            .orderByDesc(FocusRescueRecord::getId);
        Page<FocusRescueRecord> page = rescueMapper.selectPage(pq.build(), lqw);
        Map<Long, FocusChild> childMap = loadChildren(page.getRecords());
        int remindDays = remindDays();
        List<FocusRescueRecordVo> vos = page.getRecords().stream()
            .map(r -> toVo(r, childMap.get(r.getChildId()), remindDays))
            .collect(Collectors.toList());
        Page<FocusRescueRecordVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusRescueRecordVo queryById(Long id) {
        String tenantId = tenantId();
        refreshExpired(tenantId);
        FocusRescueRecord record = requireRescue(tenantId, id);
        FocusChild child = requireChild(tenantId, record.getChildId());
        scopeService.assertAccess(child);
        return toVo(record, child, remindDays());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(FocusRescueRecordBo bo) {
        if (bo == null) {
            throw new ServiceException("救助登记信息不能为空", 400);
        }
        String tenantId = tenantId();
        FocusChild child = requireChild(tenantId, bo.getChildId());
        scopeService.assertAccess(child);
        if ("0".equals(child.getStatus()) || "4".equals(child.getStatus())) {
            throw new ServiceException("作废或已归档儿童不可登记救助", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        Normalized n = validate(bo, null);
        String status = StrUtil.blankToDefault(StrUtil.trimToNull(bo.getStatus()),
            FocusConstants.RESCUE_STATUS_AUDITING);
        if (!"0".equals(status) && !"1".equals(status)) {
            throw new ServiceException("新增救助记录仅支持待申请或审核中状态", 400);
        }
        FocusRescueRecord entity = new FocusRescueRecord();
        entity.setTenantId(tenantId);
        entity.setRescueNo(bizNoGenerator.nextRescueNo());
        entity.setChildId(child.getId());
        entity.setApplyNo(n.applyNo);
        entity.setStatus(status);
        entity.setRescueType(n.rescueType);
        entity.setDisabilityType(n.disabilityType);
        entity.setDisabilityLevel(n.disabilityLevel);
        entity.setStartDate(n.startDate);
        entity.setEndDate(n.endDate);
        entity.setAgreementNo(n.agreementNo);
        entity.setAgreementStart(n.agreementStart);
        entity.setAgreementEnd(n.agreementEnd);
        entity.setFilingNo(n.filingNo);
        entity.setStandardId(bo.getStandardId());
        entity.setRemark(n.remark);
        entity.setDelFlag("0");
        rescueMapper.insert(entity);

        // 与儿童档案联动：登记救助后标记为待申请 / 已具备资格
        childMapper.update(null, Wrappers.<FocusChild>lambdaUpdate()
            .eq(FocusChild::getId, child.getId())
            .eq(FocusChild::getTenantId, tenantId)
            .set(FocusChild::getRescueEligible, "2"));

        Map<String, Object> after = snapshot(entity);
        after.put("childId", child.getId());
        after.put("childNo", child.getChildNo());
        after.put("childName", child.getName());
        auditRecorder.record(tenantId, "rescue", "add", "rescue", String.valueOf(entity.getId()),
            entity.getRescueNo(), null, truncate(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void edit(FocusRescueRecordBo bo) {
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("救助记录ID不能为空", 400);
        }
        String tenantId = tenantId();
        FocusRescueRecord record = requireRescue(tenantId, bo.getId());
        FocusChild child = requireChild(tenantId, record.getChildId());
        scopeService.assertAccess(child);
        if (bo.getChildId() != null && !Objects.equals(bo.getChildId(), record.getChildId())) {
            throw new ServiceException("不允许修改关联儿童", 400);
        }
        if (!EDITABLE.contains(record.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception("当前状态不允许修改救助信息");
        }
        FocusRescueRecordBo merged = merge(record, bo);
        Normalized n = validate(merged, record);
        Map<String, Object> before = snapshot(record);

        record.setApplyNo(n.applyNo);
        record.setRescueType(n.rescueType);
        record.setDisabilityType(n.disabilityType);
        record.setDisabilityLevel(n.disabilityLevel);
        record.setStartDate(n.startDate);
        record.setEndDate(n.endDate);
        record.setAgreementNo(n.agreementNo);
        record.setAgreementStart(n.agreementStart);
        record.setAgreementEnd(n.agreementEnd);
        record.setFilingNo(n.filingNo);
        if (bo.getStandardId() != null) {
            record.setStandardId(bo.getStandardId());
        }
        record.setRemark(n.remark);
        rescueMapper.updateById(record);

        auditRecorder.record(tenantId, "rescue", "edit", "rescue", String.valueOf(record.getId()),
            record.getRescueNo(), truncate(JSONUtil.toJsonStr(before)),
            truncate(JSONUtil.toJsonStr(snapshot(record))), "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusRescueRecordVo audit(Long id, FocusRescueAuditBo bo) {
        String tenantId = tenantId();
        FocusRescueRecord record = requireRescue(tenantId, id);
        FocusChild child = requireChild(tenantId, record.getChildId());
        scopeService.assertAccess(child);
        if (!"0".equals(record.getStatus()) && !"1".equals(record.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception("仅待申请或审核中的救助记录可审核");
        }
        if (bo == null || bo.getPass() == null) {
            throw new ServiceException("审核结论不能为空", 400);
        }
        String comment = StrUtil.trimToNull(bo.getComment());
        if (comment != null && comment.length() > 200) {
            throw new ServiceException("审核意见不能超过 200 字", 400);
        }
        if (!Boolean.TRUE.equals(bo.getPass()) && comment == null) {
            throw new ServiceException("退回时必须填写审核意见", 400);
        }
        Map<String, Object> before = snapshot(record);
        String stamp = LocalDateTime.now().format(STAMP);
        String log = "[" + stamp + " " + (Boolean.TRUE.equals(bo.getPass()) ? "审核通过" : "审核退回")
            + (comment == null ? "" : "：" + comment) + "]";
        String mergedRemark = StrUtil.isBlank(record.getRemark()) ? log : record.getRemark() + " " + log;
        record.setRemark(StrUtil.sub(mergedRemark, 0, 500));
        if (Boolean.TRUE.equals(bo.getPass())) {
            String filingNo = StrUtil.trimToNull(bo.getFilingNo());
            if (filingNo != null) {
                if (filingNo.length() > 50) {
                    throw new ServiceException("备案回执号不能超过 50 字", 400);
                }
                record.setFilingNo(filingNo);
            }
            record.setStatus(FocusConstants.RESCUE_STATUS_FILED);
            childMapper.update(null, Wrappers.<FocusChild>lambdaUpdate()
                .eq(FocusChild::getId, child.getId())
                .eq(FocusChild::getTenantId, tenantId)
                .set(FocusChild::getRescueEligible, "1"));
        } else {
            record.setStatus(FocusConstants.RESCUE_STATUS_PENDING);
            childMapper.update(null, Wrappers.<FocusChild>lambdaUpdate()
                .eq(FocusChild::getId, child.getId())
                .eq(FocusChild::getTenantId, tenantId)
                .set(FocusChild::getRescueEligible, "2"));
        }
        rescueMapper.updateById(record);

        Map<String, Object> after = snapshot(record);
        after.put("comment", comment);
        auditRecorder.record(tenantId, "rescue", "audit", "rescue", String.valueOf(record.getId()),
            record.getRescueNo(), truncate(JSONUtil.toJsonStr(before)),
            truncate(JSONUtil.toJsonStr(after)), "1", null);
        return toVo(record, child, remindDays());
    }

    @Override
    public int refreshExpired(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            return 0;
        }
        Date now = new Date();
        return rescueMapper.update(null, Wrappers.<FocusRescueRecord>lambdaUpdate()
            .eq(FocusRescueRecord::getTenantId, tenantId)
            .in(FocusRescueRecord::getStatus, FocusConstants.RESCUE_STATUS_FILED,
                FocusConstants.RESCUE_STATUS_SERVING, FocusConstants.RESCUE_STATUS_SETTLING)
            .isNotNull(FocusRescueRecord::getEndDate)
            .apply("end_date < curdate()")
            .set(FocusRescueRecord::getStatus, FocusConstants.RESCUE_STATUS_EXPIRED)
            .set(FocusRescueRecord::getUpdateTime, now));
    }

    // ==================== 内部 ====================

    private void validateBase(FocusRescueRecordBo bo) {
        if (bo == null || bo.getChildId() == null) {
            throw new ServiceException("儿童不能为空", 400);
        }
        if (StrUtil.isBlank(bo.getRescueType()) || !TYPES.contains(bo.getRescueType())) {
            throw new ServiceException("救助类型不合法（1 0-6集中 / 2 7+机构+社区+家庭 / 3 7+集中 / 4 视力）", 400);
        }
        if (bo.getStartDate() == null || bo.getEndDate() == null) {
            throw new ServiceException("救助周期起止不能为空", 400);
        }
        if (bo.getEndDate().isBefore(bo.getStartDate())) {
            throw new ServiceException("救助周期结束不能早于开始", 400);
        }
        if (bo.getAgreementStart() != null && bo.getAgreementEnd() != null
            && bo.getAgreementEnd().isBefore(bo.getAgreementStart())) {
            throw new ServiceException("协议结束不能早于协议开始", 400);
        }
    }

    private Normalized validate(FocusRescueRecordBo bo, FocusRescueRecord existing) {
        validateBase(bo);
        return new Normalized(trim(bo.getApplyNo(), 50, "救助申请编号"),
            bo.getRescueType(), trim(bo.getDisabilityType(), 20, "残疾类别"),
            trim(bo.getDisabilityLevel(), 1, "残疾等级"), bo.getStartDate(), bo.getEndDate(),
            trim(bo.getAgreementNo(), 50, "协议编号"), bo.getAgreementStart(), bo.getAgreementEnd(),
            trim(bo.getFilingNo(), 50, "备案回执号"), trim(bo.getRemark(), 500, "备注"));
    }

    private FocusRescueRecordBo merge(FocusRescueRecord record, FocusRescueRecordBo bo) {
        FocusRescueRecordBo m = new FocusRescueRecordBo();
        m.setId(record.getId());
        m.setChildId(record.getChildId());
        m.setApplyNo(bo.getApplyNo() != null ? bo.getApplyNo() : record.getApplyNo());
        m.setRescueType(bo.getRescueType() != null ? bo.getRescueType() : record.getRescueType());
        m.setDisabilityType(bo.getDisabilityType() != null ? bo.getDisabilityType() : record.getDisabilityType());
        m.setDisabilityLevel(bo.getDisabilityLevel() != null ? bo.getDisabilityLevel() : record.getDisabilityLevel());
        m.setStartDate(bo.getStartDate() != null ? bo.getStartDate() : record.getStartDate());
        m.setEndDate(bo.getEndDate() != null ? bo.getEndDate() : record.getEndDate());
        m.setAgreementNo(bo.getAgreementNo() != null ? bo.getAgreementNo() : record.getAgreementNo());
        m.setAgreementStart(bo.getAgreementStart() != null ? bo.getAgreementStart() : record.getAgreementStart());
        m.setAgreementEnd(bo.getAgreementEnd() != null ? bo.getAgreementEnd() : record.getAgreementEnd());
        m.setFilingNo(bo.getFilingNo() != null ? bo.getFilingNo() : record.getFilingNo());
        m.setRemark(bo.getRemark() != null ? bo.getRemark() : record.getRemark());
        return m;
    }

    private String trim(String v, int max, String label) {
        String s = StrUtil.trimToNull(v);
        if (s != null && s.length() > max) {
            throw new ServiceException(label + "不能超过 " + max + " 字", 400);
        }
        return s;
    }

    private FocusRescueRecord requireRescue(String tenantId, Long id) {
        if (id == null) {
            throw new ServiceException("救助记录ID不能为空", 400);
        }
        FocusRescueRecord r = rescueMapper.selectOne(Wrappers.<FocusRescueRecord>lambdaQuery()
            .eq(FocusRescueRecord::getTenantId, tenantId)
            .eq(FocusRescueRecord::getId, id));
        if (r == null) {
            throw new ServiceException("救助记录不存在", 404);
        }
        return r;
    }

    private FocusChild requireChild(String tenantId, Long childId) {
        if (childId == null) {
            throw new ServiceException("儿童不能为空", 400);
        }
        FocusChild c = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId));
        if (c == null) {
            throw new ServiceException("儿童不存在", 404);
        }
        return c;
    }

    private Map<Long, FocusChild> loadChildren(List<FocusRescueRecord> rows) {
        Set<Long> ids = rows.stream().map(FocusRescueRecord::getChildId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return childMapper.selectList(Wrappers.<FocusChild>lambdaQuery().in(FocusChild::getId, ids))
            .stream().collect(Collectors.toMap(FocusChild::getId, c -> c));
    }

    private FocusRescueRecordVo toVo(FocusRescueRecord r, FocusChild child, int remindDays) {
        FocusRescueRecordVo vo = new FocusRescueRecordVo();
        vo.setId(r.getId());
        vo.setRescueNo(r.getRescueNo());
        vo.setChildId(r.getChildId());
        vo.setChildNo(child == null ? null : child.getChildNo());
        vo.setChildName(child == null ? null : child.getName());
        vo.setApplyNo(r.getApplyNo());
        vo.setStatus(r.getStatus());
        vo.setStatusLabel(statusLabel(r.getStatus()));
        vo.setRescueType(r.getRescueType());
        vo.setRescueTypeLabel(rescueTypeLabel(r.getRescueType()));
        vo.setDisabilityType(r.getDisabilityType());
        vo.setDisabilityLevel(r.getDisabilityLevel());
        vo.setStartDate(r.getStartDate());
        vo.setEndDate(r.getEndDate());
        vo.setAgreementNo(r.getAgreementNo());
        vo.setAgreementStart(r.getAgreementStart());
        vo.setAgreementEnd(r.getAgreementEnd());
        vo.setFilingNo(r.getFilingNo());
        vo.setStandardId(r.getStandardId());
        vo.setRemark(r.getRemark());
        vo.setCreateTime(r.getCreateTime());
        vo.setUpdateTime(r.getUpdateTime());
        if (r.getEndDate() != null) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), r.getEndDate());
            vo.setDaysToExpiry(days);
            boolean expired = days < 0 || FocusConstants.RESCUE_STATUS_EXPIRED.equals(r.getStatus());
            boolean warning = !expired && days <= remindDays;
            vo.setExpiring(expired || warning);
            vo.setExpiryState(expired ? "expired" : (warning ? "warning" : "normal"));
        } else {
            vo.setExpiryState("none");
            vo.setExpiring(false);
        }
        return vo;
    }

    private String statusLabel(String s) {
        if (s == null) {
            return "";
        }
        return switch (s) {
            case "0" -> "待申请";
            case "1" -> "审核中";
            case "2" -> "已备案";
            case "3" -> "服务中";
            case "4" -> "待结算";
            case "5" -> "已结算";
            case "6" -> "已到期";
            case "7" -> "已作废";
            default -> s;
        };
    }

    private String rescueTypeLabel(String t) {
        if (t == null) {
            return "";
        }
        return switch (t) {
            case "1" -> "0-6集中";
            case "2" -> "7+机构+社区+家庭";
            case "3" -> "7+集中";
            case "4" -> "视力";
            default -> t;
        };
    }

    private int remindDays() {
        String v = sysConfigService.selectConfigByKey(FocusConstants.CONFIG_RESCUE_REMIND_DAYS);
        if (StrUtil.isBlank(v)) {
            return FocusConstants.DEFAULT_RESCUE_REMIND_DAYS;
        }
        try {
            int n = Integer.parseInt(v.trim());
            return n > 0 ? n : FocusConstants.DEFAULT_RESCUE_REMIND_DAYS;
        } catch (Exception e) {
            return FocusConstants.DEFAULT_RESCUE_REMIND_DAYS;
        }
    }

    private Map<String, Object> snapshot(FocusRescueRecord r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rescueNo", r.getRescueNo());
        m.put("childId", r.getChildId());
        m.put("applyNo", r.getApplyNo());
        m.put("status", r.getStatus());
        m.put("rescueType", r.getRescueType());
        m.put("disabilityType", r.getDisabilityType());
        m.put("disabilityLevel", r.getDisabilityLevel());
        m.put("startDate", r.getStartDate() == null ? null : r.getStartDate().toString());
        m.put("endDate", r.getEndDate() == null ? null : r.getEndDate().toString());
        m.put("agreementNo", r.getAgreementNo());
        m.put("filingNo", r.getFilingNo());
        return m;
    }

    private String truncate(String json) {
        return StrUtil.sub(json, 0, AUDIT_JSON_MAX);
    }

    private String tenantId() {
        return LoginHelper.getTenantId();
    }

    private <T> TableDataInfo<T> emptyPage(PageQuery pq) {
        PageQuery p = pq == null ? new PageQuery(1, 10) : pq;
        Page<T> page = new Page<>(p.getPageNum() == null ? 1 : p.getPageNum(),
            p.getPageSize() == null ? 10 : p.getPageSize(), 0);
        page.setRecords(List.of());
        return TableDataInfo.build(page);
    }

    private record Normalized(String applyNo, String rescueType, String disabilityType, String disabilityLevel,
                              LocalDate startDate, LocalDate endDate, String agreementNo,
                              LocalDate agreementStart, LocalDate agreementEnd, String filingNo, String remark) {
    }
}