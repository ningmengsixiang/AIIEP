package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusChildMember;
import org.dromara.focus.domain.bo.FocusChildActionBo;
import org.dromara.focus.domain.bo.FocusChildBo;
import org.dromara.focus.domain.bo.FocusChildMemberBo;
import org.dromara.focus.domain.bo.FocusChildMembersBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusChildArchiveCheckVo;
import org.dromara.focus.domain.vo.FocusChildConsentBriefVo;
import org.dromara.focus.domain.vo.FocusChildDetailVo;
import org.dromara.focus.domain.vo.FocusChildDuplicateVo;
import org.dromara.focus.domain.vo.FocusChildExportVo;
import org.dromara.focus.domain.vo.FocusChildMemberVo;
import org.dromara.focus.domain.vo.FocusChildOptionsVo;
import org.dromara.focus.domain.vo.FocusChildProfileVo;
import org.dromara.focus.domain.vo.FocusChildPlanBriefVo;
import org.dromara.focus.domain.vo.FocusChildSensitiveVo;
import org.dromara.focus.domain.vo.FocusChildVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusChildMemberMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusChildService;
import org.dromara.focus.service.support.ChildArchivePackageBuilder;
import org.dromara.focus.service.support.FocusChildProfileBuilder;
import org.dromara.system.domain.SysDept;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.service.ISysOssService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 儿童档案服务实现（F2.1 / F2.5 / F2.6，T06）
 *
 * @author aiep-focus
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusChildServiceImpl implements IFocusChildService {

    private static final String STATUS_ACTIVE = "1";
    private static final String STATUS_PAUSED = "2";
    private static final String STATUS_CLOSED = "3";
    private static final String STATUS_ARCHIVED = "4";
    private static final String STATUS_VOID = "0";

    private static final List<String> GENDERS = List.of("0", "1", "2");
    private static final List<String> CERT_TYPES = List.of("1", "2", "3", "4");
    private static final List<String> DISABILITY_TAGS = List.of("1", "2", "3", "4", "5", "6", "7");
    private static final List<String> RESCUE_ELIGIBLE = List.of("0", "1", "2");
    private static final List<String> MEMBER_ROLES = List.of("1", "2", "3", "4");

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int AUDIT_JSON_MAX = 2000;
    private static final int EXPORT_URL_EXPIRE_SECONDS = 900;

    private final FocusChildMapper baseMapper;
    private final FocusChildMemberMapper memberMapper;
    private final ChildScopeService scopeService;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;
    private final ChildArchivePackageBuilder archivePackageBuilder;
    private final FocusChildProfileBuilder profileBuilder;
    private final JdbcTemplate jdbcTemplate;
    private final SysDeptMapper sysDeptMapper;
    private final SysUserMapper sysUserMapper;
    private final ISysOssService sysOssService;

    // ==================== 查询 ====================

    @Override
    public TableDataInfo<FocusChildVo> queryPageList(FocusChildBo bo, PageQuery pageQuery) {
        FocusChildBo q = bo == null ? new FocusChildBo() : bo;
        LambdaQueryWrapper<FocusChild> lqw = Wrappers.lambdaQuery();
        lqw.like(StrUtil.isNotBlank(q.getChildNo()), FocusChild::getChildNo, q.getChildNo())
            .like(StrUtil.isNotBlank(q.getName()), FocusChild::getName, q.getName())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusChild::getStatus, q.getStatus())
            .eq(q.getDeptId() != null, FocusChild::getDeptId, q.getDeptId())
            .eq(StrUtil.isNotBlank(q.getConsentStatus()), FocusChild::getConsentStatus, q.getConsentStatus());
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null) {
            if (visible.isEmpty()) {
                Page<FocusChildVo> empty = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize(), 0);
                return TableDataInfo.build(empty);
            }
            lqw.in(FocusChild::getId, visible);
        }
        lqw.orderByDesc(FocusChild::getCreateTime).orderByDesc(FocusChild::getId);
        Page<FocusChild> page = baseMapper.selectPage(pageQuery.build(), lqw);
        List<FocusChildVo> vos = convertList(page.getRecords());
        Page<FocusChildVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusChildDetailVo queryDetail(Long id) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        FocusChildDetailVo vo = new FocusChildDetailVo();
        BeanUtil.copyProperties(toVo(child, deptNamesOf(child), userNamesOf(child)), vo);
        vo.setMembers(listMembers(child.getId()));
        vo.setConsents(listConsents(child.getId()));
        vo.setPlans(listPlans(child.getId()));
        return vo;
    }

    @Override
    public FocusChildProfileVo queryProfile(Long id) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        return profileBuilder.build(child);
    }

    @Override
    public List<FocusChildDuplicateVo> checkDuplicate(String name, LocalDate birthDate, String certTail) {
        if (StrUtil.isBlank(name) || birthDate == null) {
            return new ArrayList<>();
        }
        List<FocusChild> list = baseMapper.selectList(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getName, name.trim())
            .eq(FocusChild::getBirthDate, birthDate)
            .orderByDesc(FocusChild::getId));
        String tail = StrUtil.trim(certTail);
        List<FocusChildDuplicateVo> result = new ArrayList<>();
        for (FocusChild c : list) {
            if (StrUtil.isNotBlank(tail)) {
                String cert = c.getCertNoEnc();
                if (cert == null || !cert.endsWith(tail)) {
                    continue;
                }
            }
            FocusChildDuplicateVo d = new FocusChildDuplicateVo();
            d.setId(c.getId());
            d.setChildNo(c.getChildNo());
            d.setName(c.getName());
            d.setBirthDate(c.getBirthDate());
            d.setStatus(c.getStatus());
            d.setCertNoMask(maskCert(c.getCertNoEnc()));
            result.add(d);
        }
        return result;
    }

    // ==================== 建档 / 编辑 / 成员 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addChild(FocusChildBo bo) {
        String tenantId = tenantId();
        validateProfile(bo, true);
        String childNo = bizNoGenerator.nextChildNo();

        FocusChild entity = new FocusChild();
        entity.setTenantId(tenantId);
        entity.setChildNo(childNo);
        entity.setName(StrUtil.trim(bo.getName()));
        entity.setGender(bo.getGender());
        entity.setBirthDate(bo.getBirthDate());
        entity.setCertType(StrUtil.trimToNull(bo.getCertType()));
        entity.setCertNoEnc(StrUtil.trimToNull(bo.getCertNo()));
        entity.setDisabilityTags(normalizeTags(bo.getDisabilityTags()));
        entity.setGuardianNameEnc(StrUtil.trimToNull(bo.getGuardianName()));
        entity.setGuardianRelation(StrUtil.trimToNull(bo.getGuardianRelation()));
        entity.setGuardianPhoneEnc(StrUtil.trimToNull(bo.getGuardianPhone()));
        entity.setDeptId(bo.getDeptId());
        entity.setClassName(StrUtil.trimToNull(bo.getClassName()));
        entity.setPrimaryUserId(bo.getPrimaryUserId());
        entity.setStatus(STATUS_ACTIVE);
        entity.setConsentStatus("0");
        entity.setRescueEligible(StrUtil.isBlank(bo.getRescueEligible()) ? "0" : bo.getRescueEligible());
        entity.setIntakeDate(bo.getIntakeDate());
        entity.setSource("1");
        entity.setRemark(StrUtil.trimToNull(bo.getRemark()));
        entity.setDelFlag("0");
        baseMapper.insert(entity);

        FocusChildMember member = new FocusChildMember();
        member.setTenantId(tenantId);
        member.setChildId(entity.getId());
        member.setUserId(bo.getPrimaryUserId());
        member.setMemberRole(inferMemberRole(bo.getPrimaryUserId()));
        member.setIsPrimary("1");
        member.setDelFlag("0");
        memberMapper.insert(member);

        auditRecorder.record(tenantId, "child", "add", "child", String.valueOf(entity.getId()), entity.getName(),
            null, truncateJson(JSONUtil.toJsonStr(safeSummary(entity))), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editChild(FocusChildBo bo) {
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("儿童ID不能为空");
        }
        FocusChild child = requireChild(bo.getId());
        scopeService.assertAccess(child);
        assertEditable(child);
        validateProfile(bo, false);
        String tenantId = tenantId();
        String before = truncateJson(JSONUtil.toJsonStr(safeSummary(child)));

        // 必填基础字段 + 非空才覆盖的加密字段（entity 参数才能走字段加密拦截器）
        FocusChild entity = new FocusChild();
        entity.setId(child.getId());
        entity.setName(StrUtil.trim(bo.getName()));
        entity.setGender(bo.getGender());
        entity.setBirthDate(bo.getBirthDate());
        entity.setDeptId(bo.getDeptId());
        if (StrUtil.isNotBlank(bo.getCertNo())) {
            entity.setCertNoEnc(StrUtil.trim(bo.getCertNo()));
        }
        if (StrUtil.isNotBlank(bo.getGuardianName())) {
            entity.setGuardianNameEnc(StrUtil.trim(bo.getGuardianName()));
        }
        if (StrUtil.isNotBlank(bo.getGuardianPhone())) {
            entity.setGuardianPhoneEnc(StrUtil.trim(bo.getGuardianPhone()));
        }

        // 允许清空的普通字段走 wrapper set（均非加密字段）
        LambdaUpdateWrapper<FocusChild> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusChild::getId, child.getId())
            .set(FocusChild::getCertType, StrUtil.trimToNull(bo.getCertType()))
            .set(FocusChild::getDisabilityTags, normalizeTags(bo.getDisabilityTags()))
            .set(FocusChild::getGuardianRelation, StrUtil.trimToNull(bo.getGuardianRelation()))
            .set(FocusChild::getClassName, StrUtil.trimToNull(bo.getClassName()))
            .set(FocusChild::getRescueEligible,
                StrUtil.isBlank(bo.getRescueEligible()) ? "0" : bo.getRescueEligible())
            .set(FocusChild::getIntakeDate, bo.getIntakeDate())
            .set(FocusChild::getRemark, StrUtil.trimToNull(bo.getRemark()));
        // 加密字段留空 = 不修改（明文不回显给前端；需要清空时另行走人工流程）
        baseMapper.update(entity, uw);

        FocusChild after = baseMapper.selectById(child.getId());
        auditRecorder.record(tenantId, "child", "edit", "child", String.valueOf(child.getId()), after.getName(),
            before, truncateJson(JSONUtil.toJsonStr(safeSummary(after))), "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMembers(FocusChildMembersBo bo) {
        if (bo == null || bo.getChildId() == null) {
            throw new ServiceException("儿童ID不能为空");
        }
        FocusChild child = requireChild(bo.getChildId());
        scopeService.assertAccess(child);
        assertEditable(child);
        String tenantId = tenantId();

        List<FocusChildMemberBo> items = bo.getMembers();
        if (items == null || items.isEmpty()) {
            throw new ServiceException("团队成员不能为空");
        }
        Set<Long> userIds = new LinkedHashSet<>();
        int primaryCount = 0;
        Long primaryUserId = null;
        for (FocusChildMemberBo m : items) {
            if (m == null || m.getUserId() == null) {
                throw new ServiceException("成员用户ID不能为空");
            }
            if (!userIds.add(m.getUserId())) {
                throw new ServiceException("团队成员重复：" + m.getUserId());
            }
            if (!MEMBER_ROLES.contains(m.getMemberRole())) {
                throw new ServiceException("成员角色不合法");
            }
            String ip = StrUtil.blankToDefault(m.getIsPrimary(), "0");
            if (!"0".equals(ip) && !"1".equals(ip)) {
                throw new ServiceException("是否主责取值不合法");
            }
            if ("1".equals(ip)) {
                primaryCount++;
                if (primaryUserId == null) {
                    primaryUserId = m.getUserId();
                }
            }
        }
        if (primaryCount < 1) {
            throw FocusErrorCode.MEMBER_KEEP_PRIMARY.exception();
        }
        Set<Long> existingUsers = sysUserMapper.selectByIds(userIds).stream()
            .map(SysUser::getUserId).collect(Collectors.toSet());
        for (Long uid : userIds) {
            if (!existingUsers.contains(uid)) {
                throw new ServiceException("成员用户不存在：" + uid);
            }
        }

        List<FocusChildMember> beforeRows = memberMapper.selectList(Wrappers.<FocusChildMember>lambdaQuery()
            .eq(FocusChildMember::getChildId, child.getId()));
        String before = truncateJson(JSONUtil.toJsonStr(memberBrief(beforeRows)));

        // 含已软删行一起取出：唯一键 (tenant_id, child_id, user_id) 下复用旧行
        List<FocusChildMember> allRows = memberMapper.selectAllIncludingDeleted(child.getId());
        Map<Long, FocusChildMember> existingByUser = new HashMap<>();
        for (FocusChildMember row : allRows) {
            existingByUser.put(row.getUserId(), row);
        }
        // 1) 移出名单的成员置软删
        for (FocusChildMember row : allRows) {
            if (!userIds.contains(row.getUserId()) && !"1".equals(row.getDelFlag())) {
                LambdaUpdateWrapper<FocusChildMember> uw = Wrappers.lambdaUpdate();
                uw.eq(FocusChildMember::getId, row.getId()).set(FocusChildMember::getDelFlag, "1");
                memberMapper.update(null, uw);
            }
        }
        // 2) 新增 / 复用更新
        for (FocusChildMemberBo m : items) {
            String isPrimary = StrUtil.blankToDefault(m.getIsPrimary(), "0");
            FocusChildMember row = existingByUser.get(m.getUserId());
            if (row == null) {
                FocusChildMember nm = new FocusChildMember();
                nm.setTenantId(tenantId);
                nm.setChildId(child.getId());
                nm.setUserId(m.getUserId());
                nm.setMemberRole(m.getMemberRole());
                nm.setIsPrimary(isPrimary);
                nm.setRemark(StrUtil.trimToNull(m.getRemark()));
                nm.setDelFlag("0");
                memberMapper.insert(nm);
            } else {
                // 复用既有行（含已软删行）并置回 del_flag='0'，原生 SQL 绕过 @TableLogic 追加条件
                memberMapper.reactivate(row.getId(), m.getMemberRole(), isPrimary, StrUtil.trimToNull(m.getRemark()));
            }
        }
        // 3) 同步主档 primary_user_id
        LambdaUpdateWrapper<FocusChild> cuw = Wrappers.lambdaUpdate();
        cuw.eq(FocusChild::getId, child.getId()).set(FocusChild::getPrimaryUserId, primaryUserId);
        baseMapper.update(null, cuw);

        List<FocusChildMember> afterRows = memberMapper.selectList(Wrappers.<FocusChildMember>lambdaQuery()
            .eq(FocusChildMember::getChildId, child.getId()));
        auditRecorder.record(tenantId, "child", "edit", "child_member", String.valueOf(child.getId()), child.getName(),
            before, truncateJson(JSONUtil.toJsonStr(memberBrief(afterRows))), "1", null);
    }

    // ==================== 状态动作 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pause(Long id, FocusChildActionBo bo) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        if (!STATUS_ACTIVE.equals(child.getStatus())) {
            throw stateNotAllowed("当前状态不允许暂停（仅「在训」可暂停）");
        }
        String reason = bo == null ? null : StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("暂停原因不能为空");
        }
        LambdaUpdateWrapper<FocusChild> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusChild::getId, id).eq(FocusChild::getStatus, STATUS_ACTIVE)
            .set(FocusChild::getStatus, STATUS_PAUSED);
        baseMapper.update(null, uw);
        auditAction(child, "pause", reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resume(Long id) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        if (!STATUS_PAUSED.equals(child.getStatus())) {
            throw stateNotAllowed("当前状态不允许恢复（仅「暂停」可恢复）");
        }
        if (!"1".equals(child.getConsentStatus())) {
            throw FocusErrorCode.CONSENT_REQUIRED.exception();
        }
        LambdaUpdateWrapper<FocusChild> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusChild::getId, id).eq(FocusChild::getStatus, STATUS_PAUSED)
            .set(FocusChild::getStatus, STATUS_ACTIVE);
        baseMapper.update(null, uw);
        auditAction(child, "resume", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusChildArchiveCheckVo close(Long id, FocusChildActionBo bo) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        if (!STATUS_ACTIVE.equals(child.getStatus()) && !STATUS_PAUSED.equals(child.getStatus())) {
            throw stateNotAllowed("当前状态不允许结案（仅「在训 / 暂停」可结案）");
        }
        String reason = bo == null ? null : StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("结案原因不能为空");
        }
        FocusChildArchiveCheckVo check = doArchiveCheck(child);
        LambdaUpdateWrapper<FocusChild> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusChild::getId, id).eq(FocusChild::getStatus, child.getStatus())
            .set(FocusChild::getStatus, STATUS_CLOSED)
            .set(FocusChild::getCloseReason, reason)
            .set(FocusChild::getCloseTime, new Date());
        baseMapper.update(null, uw);
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("missing", check.getMissing().stream()
            .map(FocusChildArchiveCheckVo.MissingItem::getCode).collect(Collectors.toList()));
        auditAction(child, "close", reason, extra);
        return check;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archive(Long id, FocusChildActionBo bo) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        if (!STATUS_CLOSED.equals(child.getStatus())) {
            throw stateNotAllowed("当前状态不允许归档（仅「结案」可归档）");
        }
        FocusChildArchiveCheckVo check = doArchiveCheck(child);
        boolean ignore = bo != null && Boolean.TRUE.equals(bo.getIgnoreIncomplete());
        if (!check.isPassed() && !ignore) {
            String labels = check.getMissing().stream()
                .map(FocusChildArchiveCheckVo.MissingItem::getLabel).collect(Collectors.joining("、"));
            throw new ServiceException("档案完整性检查未通过，缺失项：" + labels, 400);
        }
        LambdaUpdateWrapper<FocusChild> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusChild::getId, id).eq(FocusChild::getStatus, STATUS_CLOSED)
            .set(FocusChild::getStatus, STATUS_ARCHIVED)
            .set(FocusChild::getArchiveTime, new Date());
        baseMapper.update(null, uw);
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("missing", check.getMissing().stream()
            .map(FocusChildArchiveCheckVo.MissingItem::getCode).collect(Collectors.toList()));
        extra.put("ignoreIncomplete", ignore);
        auditAction(child, "archive", bo == null ? null : StrUtil.trimToNull(bo.getReason()), extra);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void invalidate(Long id, FocusChildActionBo bo) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        if (STATUS_ARCHIVED.equals(child.getStatus())) {
            throw stateNotAllowed("已归档档案不可作废");
        }
        Long activePlans = jdbcTemplate.queryForObject(
            "select count(*) from focus_iep_plan where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "and status in ('3','4','5')", Long.class, tenantId(), id);
        if (activePlans != null && activePlans > 0) {
            throw new ServiceException("该儿童存在执行中或待复评的计划，无法作废", 40904);
        }
        LambdaUpdateWrapper<FocusChild> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusChild::getId, id)
            .set(FocusChild::getStatus, STATUS_VOID)
            .set(FocusChild::getDelFlag, "1");
        baseMapper.update(null, uw);
        auditAction(child, "invalidate", bo == null ? null : StrUtil.trimToNull(bo.getReason()));
    }

    @Override
    public FocusChildArchiveCheckVo archiveCheck(Long id) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        return doArchiveCheck(child);
    }

    // ==================== 导出 / 敏感字段 ====================

    @Override
    public FocusChildExportVo exportArchive(Long id) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        String tenantId = tenantId();
        Date now = new Date();
        String exportedAt = LocalDateTime.now().format(DATE_TIME);
        String orgName = jdbcTemplate.query(
            "select org_name from focus_org_profile where tenant_id = ? limit 1",
            rs -> rs.next() ? rs.getString(1) : null, tenantId);
        String operator = operatorName();
        String watermark = StrUtil.blankToDefault(orgName, "AI-IEP") + " | " + exportedAt
            + " | 操作人:" + operator + " | AI-IEP";

        Map<String, Object> archive = buildArchive(child, tenantId, orgName, operator, exportedAt);
        File zip = null;
        try {
            zip = archivePackageBuilder.buildZip(child.getChildNo(), archive, watermark);
            SysOssVo oss = sysOssService.upload(zip);
            String url = OssFactory.instance().createPresignedGetUrl(oss.getFileName(),
                Duration.ofSeconds(EXPORT_URL_EXPIRE_SECONDS));
            FocusChildExportVo vo = new FocusChildExportVo();
            vo.setOssId(oss.getOssId());
            vo.setFileName(oss.getOriginalName());
            vo.setUrl(url);
            vo.setExpireSeconds(EXPORT_URL_EXPIRE_SECONDS);
            vo.setWatermark(watermark);
            vo.setExportedAt(now);

            Map<String, Object> after = new LinkedHashMap<>();
            after.put("ossId", oss.getOssId());
            after.put("fileName", oss.getOriginalName());
            after.put("watermark", watermark);
            after.put("reportCount", archive.get("reports") instanceof List<?> l ? l.size() : 0);
            after.put("reportSummaryCount", archive.get("reportSummaries") instanceof List<?> l ? l.size() : 0);
            auditRecorder.record(tenantId, "child", "export", "child", String.valueOf(child.getId()), child.getName(),
                null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
            return vo;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("儿童档案包导出失败 childId={}", id, e);
            throw new ServiceException("档案包导出失败：" + e.getMessage());
        } finally {
            archivePackageBuilder.cleanup(zip);
        }
    }

    @Override
    public FocusChildSensitiveVo querySensitive(Long id) {
        FocusChild child = requireChild(id);
        scopeService.assertAccess(child);
        FocusChildSensitiveVo vo = new FocusChildSensitiveVo();
        vo.setCertNo(child.getCertNoEnc());
        vo.setGuardianName(child.getGuardianNameEnc());
        vo.setGuardianPhone(child.getGuardianPhoneEnc());

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("childNo", child.getChildNo());
        after.put("fields", List.of("certNo", "guardianName", "guardianPhone"));
        auditRecorder.record(tenantId(), "child", "view_field", "child", String.valueOf(child.getId()), child.getName(),
            null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return vo;
    }

    // ==================== 内部：完整性检查 ====================

    private FocusChildArchiveCheckVo doArchiveCheck(FocusChild c) {
        String tenantId = tenantId();
        Long childId = c.getId();
        FocusChildArchiveCheckVo vo = new FocusChildArchiveCheckVo();
        vo.setCheckedAt(new Date());

        boolean basic = StrUtil.isNotBlank(c.getCertNoEnc())
            && StrUtil.isNotBlank(c.getGuardianNameEnc())
            && StrUtil.isNotBlank(c.getGuardianPhoneEnc());
        addCheck(vo, "basic", "基本信息（证件号、监护人）", "证件号或监护人信息不完整", basic);

        Long primaryCount = count("select count(*) from focus_child_member where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and is_primary = '1'", tenantId, childId);
        addCheck(vo, "primary", "主责教师 / 治疗师", "未设置主责教师或治疗师",
            c.getPrimaryUserId() != null && primaryCount > 0);

        Long consent = count("select count(*) from focus_consent_record where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and status = '1' and expire_date >= curdate()", tenantId, childId);
        addCheck(vo, "consent", "知情同意书（协议备案）", "未找到当前有效的知情同意记录", consent > 0);

        Long assessment = count("select count(*) from focus_assessment where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and status = '3'", tenantId, childId);
        addCheck(vo, "assessment", "评估", "未找到已完成复核的评估记录", assessment > 0);

        Long plan = count("select count(*) from focus_iep_plan where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and status in ('3','4','5','6')", tenantId, childId);
        addCheck(vo, "plan", "个别化计划", "未找到已生效的个别化教育 / 康复计划", plan > 0);

        Long session = count("select count(*) from focus_training_session where tenant_id = ? and child_id = ? "
            + "and status in ('1','2')", tenantId, childId);
        Long serviceLog = count("select count(*) from focus_service_log where tenant_id = ? and child_id = ? "
            + "and del_flag = '0'", tenantId, childId);
        addCheck(vo, "service", "服务记录", "未找到训练场次或服务记录", session + serviceLog > 0);

        Long stageReview = count("select count(*) from focus_stage_review where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and status = '2'", tenantId, childId);
        Long report = count("select count(*) from focus_report where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and status = '2' and report_type in ('1','2','3')", tenantId, childId);
        addCheck(vo, "stageReview", "阶段 / 效果评估", "未找到已确认的阶段评量或已签发报告",
            stageReview + report > 0);

        Long planSign = count("select count(*) from focus_iep_plan where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and sign_record_json is not null and json_length(sign_record_json) > 0",
            tenantId, childId);
        Long reportSign = count("select count(*) from focus_report where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and signed_by is not null and signed_by <> ''", tenantId, childId);
        addCheck(vo, "sign", "签字确认", "未找到计划签字或报告签发记录", planSign + reportSign > 0);

        Long rescueCount = count("select count(*) from focus_rescue_record where tenant_id = ? and child_id = ? "
            + "and del_flag = '0' and status in ('2','3','4','5','6')", tenantId, childId);
        if (rescueCount > 0) {
            Long rescueFiled = count("select count(*) from focus_rescue_record where tenant_id = ? and child_id = ? "
                + "and del_flag = '0' and status in ('2','3','4','5','6') "
                + "and agreement_no is not null and agreement_no <> '' and filing_no is not null and filing_no <> ''",
                tenantId, childId);
            addCheck(vo, "rescueFiling", "救助协议备案", "救助对象缺少协议编号或备案回执号", rescueFiled > 0);
        }

        vo.setPassed(vo.getMissing().isEmpty());
        return vo;
    }

    private void addCheck(FocusChildArchiveCheckVo vo, String code, String label, String hint, boolean ok) {
        FocusChildArchiveCheckVo.MissingItem item = new FocusChildArchiveCheckVo.MissingItem(code, label, hint);
        if (ok) {
            vo.getDone().add(item);
        } else {
            vo.getMissing().add(item);
        }
    }

    private Long count(String sql, Object... args) {
        Long n = jdbcTemplate.queryForObject(sql, Long.class, args);
        return n == null ? 0L : n;
    }

    // ==================== 内部：档案包数据 ====================

    private Map<String, Object> buildArchive(FocusChild child, String tenantId, String orgName, String operator,
                                             String exportedAt) {
        Long childId = child.getId();
        Map<String, Object> archive = new LinkedHashMap<>();
        archive.put("orgName", orgName);
        archive.put("exportedAt", exportedAt);
        archive.put("operator", operator);

        Map<String, Object> c = new LinkedHashMap<>();
        c.put("childNo", child.getChildNo());
        c.put("name", child.getName());
        c.put("gender", child.getGender());
        c.put("birthDate", str(child.getBirthDate()));
        c.put("certType", child.getCertType());
        c.put("certNoMask", maskCert(child.getCertNoEnc()));
        c.put("disabilityTags", child.getDisabilityTags());
        c.put("guardianNameMask", maskName(child.getGuardianNameEnc()));
        c.put("guardianRelation", child.getGuardianRelation());
        c.put("guardianPhoneMask", maskPhone(child.getGuardianPhoneEnc()));
        c.put("deptName", deptNamesOf(child).get(child.getDeptId()));
        c.put("className", child.getClassName());
        c.put("primaryUserName", userNamesOf(child).get(child.getPrimaryUserId()));
        c.put("status", child.getStatus());
        c.put("consentStatus", child.getConsentStatus());
        c.put("rescueEligible", child.getRescueEligible());
        c.put("intakeDate", str(child.getIntakeDate()));
        c.put("source", child.getSource());
        c.put("closeReason", child.getCloseReason());
        c.put("closeTime", fmtDate(child.getCloseTime()));
        c.put("archiveTime", fmtDate(child.getArchiveTime()));
        c.put("remark", child.getRemark());
        archive.put("child", c);

        archive.put("consents", jdbcTemplate.queryForList(
            "select consent_no as consentNo, consent_type as consentType, scope as scope, "
                + "date_format(sign_time, '%Y-%m-%d %H:%i:%s') as signTime, "
                + "date_format(expire_date, '%Y-%m-%d') as expireDate, status as status "
                + "from focus_consent_record where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "order by sign_time desc, id desc", tenantId, childId));
        archive.put("assessments", jdbcTemplate.queryForList(
            "select assessment_no as assessmentNo, assess_type as assessType, "
                + "date_format(assess_date, '%Y-%m-%d') as assessDate, status as status, total_score as totalScore "
                + "from focus_assessment where tenant_id = ? and child_id = ? and del_flag = '0' order by id desc",
            tenantId, childId));
        archive.put("plans", jdbcTemplate.queryForList(
            "select plan_no as planNo, plan_type as planType, version_no as versionNo, status as status, "
                + "date_format(cycle_start, '%Y-%m-%d') as cycleStart, "
                + "date_format(cycle_end, '%Y-%m-%d') as cycleEnd, "
                + "date_format(effective_at, '%Y-%m-%d %H:%i:%s') as effectiveAt "
                + "from focus_iep_plan where tenant_id = ? and child_id = ? and del_flag = '0' order by id desc",
            tenantId, childId));

        Map<String, Object> summary = new LinkedHashMap<>();
        jdbcTemplate.query(
            "select count(*) as cnt, coalesce(sum(duration_sec), 0) as totalSec, "
                + "coalesce(sum(case when status = '1' then 1 else 0 end), 0) as completed, "
                + "coalesce(sum(case when status = '2' then 1 else 0 end), 0) as aborted "
                + "from focus_training_session where tenant_id = ? and child_id = ?",
            rs -> {
                long totalSec = rs.getLong("totalSec");
                summary.put("count", rs.getLong("cnt"));
                summary.put("totalMinutes", Math.round(totalSec / 60.0));
                summary.put("completed", rs.getLong("completed"));
                summary.put("aborted", rs.getLong("aborted"));
            }, tenantId, childId);
        archive.put("trainingSummary", summary);

        archive.put("reports", jdbcTemplate.queryForList(
            "select report_no as reportNo, report_type as reportType, status as status, "
                + "date_format(period_start, '%Y-%m-%d') as periodStart, "
                + "date_format(period_end, '%Y-%m-%d') as periodEnd, "
                + "date_format(signed_at, '%Y-%m-%d %H:%i:%s') as signedAt, "
                + "coalesce(export_count, 0) as exportCount "
                + "from focus_report where tenant_id = ? and child_id = ? and del_flag = '0' order by id desc",
            tenantId, childId));
        archive.put("reportSummaries", buildReportSummaries(tenantId, childId));
        archive.put("meetings", jdbcTemplate.queryForList(
            "select meeting_no as meetingNo, date_format(meeting_time, '%Y-%m-%d %H:%i') as meetingTime, "
                + "place as place, minutes as minutes "
                + "from focus_team_meeting where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "order by meeting_time desc, id desc", tenantId, childId));
        archive.put("stageReviews", jdbcTemplate.queryForList(
            "select review_no as reviewNo, plan_version as planVersion, "
                + "date_format(review_date, '%Y-%m-%d') as reviewDate, status as status, overall_rate as overallRate "
                + "from focus_stage_review where tenant_id = ? and child_id = ? and del_flag = '0' order by id desc",
            tenantId, childId));

        List<Map<String, Object>> signRecords = new ArrayList<>();
        List<Map<String, Object>> planSigns = jdbcTemplate.queryForList(
            "select plan_no as bizNo, version_no as ver, sign_record_json as signRecord, "
                + "date_format(effective_at, '%Y-%m-%d %H:%i:%s') as signTime "
                + "from focus_iep_plan where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "and sign_record_json is not null and json_length(sign_record_json) > 0 order by id desc",
            tenantId, childId);
        for (Map<String, Object> row : planSigns) {
            Map<String, Object> rec = new LinkedHashMap<>();
            rec.put("type", "计划签字");
            rec.put("bizNo", row.get("bizNo"));
            rec.put("signer", "见签字记录（版本 v" + row.get("ver") + "）");
            rec.put("signTime", row.get("signTime"));
            signRecords.add(rec);
        }
        List<Map<String, Object>> reportSigns = jdbcTemplate.queryForList(
            "select r.report_no as bizNo, "
                + "coalesce(u.nick_name, u.user_name, r.signed_by) as signer, "
                + "date_format(r.signed_at, '%Y-%m-%d %H:%i:%s') as signTime "
                + "from focus_report r left join sys_user u on u.user_id = cast(r.signed_by as unsigned) "
                + "and u.del_flag = '0' and u.tenant_id = r.tenant_id "
                + "where r.tenant_id = ? and r.child_id = ? and r.del_flag = '0' "
                + "and r.signed_by is not null and r.signed_by <> '' order by r.id desc", tenantId, childId);
        for (Map<String, Object> row : reportSigns) {
            Map<String, Object> rec = new LinkedHashMap<>();
            rec.put("type", "报告签发");
            rec.put("bizNo", row.get("bizNo"));
            rec.put("signer", row.get("signer"));
            rec.put("signTime", row.get("signTime"));
            signRecords.add(rec);
        }
        archive.put("signRecords", signRecords);
        return archive;
    }

    /** 报告关键结论摘要（T22 档案包导出完善：随报告快照沉淀趋势、目标达成、训练与建议概要） */
    private List<Map<String, Object>> buildReportSummaries(String tenantId, Long childId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select report_no as reportNo, report_type as reportType, status as status, "
                + "snapshot_json as snapshotJson, coalesce(export_count, 0) as exportCount "
                + "from focus_report where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "order by period_end desc, id desc", tenantId, childId);
        List<Map<String, Object>> summaries = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("reportNo", row.get("reportNo"));
            summary.put("reportType", row.get("reportType"));
            summary.put("status", row.get("status"));
            summary.put("exportCount", row.get("exportCount"));
            Object raw = row.get("snapshotJson");
            if (raw != null && StrUtil.isNotBlank(String.valueOf(raw))) {
                try {
                    JSONObject snapshot = JSONUtil.parseObj(String.valueOf(raw));
                    summary.put("trend", snapshot.getStr("trend"));
                    JSONObject trend = snapshot.getJSONObject("trendDetail");
                    if (trend != null) {
                        summary.put("baseAvgRatio", trend.getBigDecimal("baseAvgRatio"));
                        summary.put("currentAvgRatio", trend.getBigDecimal("currentAvgRatio"));
                        summary.put("delta", trend.getBigDecimal("delta"));
                    }
                    JSONObject training = snapshot.getJSONObject("training");
                    if (training != null) {
                        summary.put("trainingSessions", training.get("sessions"));
                        summary.put("trainingMinutes", training.get("totalMinutes"));
                        summary.put("attendanceRate", training.get("attendanceRate"));
                    }
                    cn.hutool.json.JSONArray goals = snapshot.getJSONArray("goalAchievement");
                    if (goals != null) {
                        int achieved = 0;
                        int partial = 0;
                        int notAchieved = 0;
                        int notApplicable = 0;
                        for (Object g : goals) {
                            if (g instanceof JSONObject go) {
                                String lv = go.getStr("achieveLevel");
                                if ("1".equals(lv)) {
                                    achieved++;
                                } else if ("2".equals(lv)) {
                                    partial++;
                                } else if ("3".equals(lv)) {
                                    notAchieved++;
                                } else if ("4".equals(lv)) {
                                    notApplicable++;
                                }
                            }
                        }
                        summary.put("goalTotal", goals.size());
                        summary.put("goalAchieved", achieved);
                        summary.put("goalPartial", partial);
                        summary.put("goalNotAchieved", notAchieved);
                        summary.put("goalNotApplicable", notApplicable);
                    }
                    summary.put("suggestions", snapshot.getStr("suggestions"));
                    summary.put("disclaimer", snapshot.getStr("disclaimer"));
                    JSONObject signature = snapshot.getJSONObject("signature");
                    if (signature != null) {
                        summary.put("signedBy", signature.getStr("signedBy"));
                        summary.put("signedAt", signature.getStr("signedAt"));
                    }
                } catch (Exception e) {
                    log.warn("解析档案报告摘要快照失败 reportNo={}: {}", row.get("reportNo"), e.getMessage());
                }
            }
            summaries.add(summary);
        }
        return summaries;
    }

    // ==================== 内部：详情摘要查询 ====================

    private List<FocusChildMemberVo> listMembers(Long childId) {
        List<FocusChildMember> rows = memberMapper.selectList(Wrappers.<FocusChildMember>lambdaQuery()
            .eq(FocusChildMember::getChildId, childId)
            .orderByDesc(FocusChildMember::getIsPrimary)
            .orderByAsc(FocusChildMember::getId));
        Set<Long> ids = rows.stream().map(FocusChildMember::getUserId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> names = userNames(ids);
        List<FocusChildMemberVo> list = new ArrayList<>();
        for (FocusChildMember m : rows) {
            FocusChildMemberVo v = BeanUtil.copyProperties(m, FocusChildMemberVo.class);
            v.setUserName(names.get(m.getUserId()));
            list.add(v);
        }
        return list;
    }

    private List<FocusChildConsentBriefVo> listConsents(Long childId) {
        return jdbcTemplate.query(
            "select id, consent_no, consent_type, scope, sign_time, expire_date, status "
                + "from focus_consent_record where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "order by sign_time desc, id desc",
            (rs, rowNum) -> {
                FocusChildConsentBriefVo v = new FocusChildConsentBriefVo();
                v.setId(rs.getLong("id"));
                v.setConsentNo(rs.getString("consent_no"));
                v.setConsentType(rs.getString("consent_type"));
                int scope = rs.getInt("scope");
                v.setScope(rs.wasNull() ? null : scope);
                Timestamp st = rs.getTimestamp("sign_time");
                v.setSignTime(st == null ? null : new Date(st.getTime()));
                java.sql.Date ed = rs.getDate("expire_date");
                v.setExpireDate(ed == null ? null : ed.toLocalDate());
                v.setStatus(rs.getString("status"));
                return v;
            }, tenantId(), childId);
    }

    private List<FocusChildPlanBriefVo> listPlans(Long childId) {
        return jdbcTemplate.query(
            "select id, plan_no, plan_type, version_no, status, cycle_start, cycle_end, is_current "
                + "from focus_iep_plan where tenant_id = ? and child_id = ? and del_flag = '0' "
                + "order by version_no desc, id desc",
            (rs, rowNum) -> {
                FocusChildPlanBriefVo v = new FocusChildPlanBriefVo();
                v.setId(rs.getLong("id"));
                v.setPlanNo(rs.getString("plan_no"));
                v.setPlanType(rs.getString("plan_type"));
                v.setVersionNo(rs.getString("version_no"));
                v.setStatus(rs.getString("status"));
                java.sql.Date cs = rs.getDate("cycle_start");
                v.setCycleStart(cs == null ? null : cs.toLocalDate());
                java.sql.Date ce = rs.getDate("cycle_end");
                v.setCycleEnd(ce == null ? null : ce.toLocalDate());
                v.setIsCurrent(rs.getString("is_current"));
                return v;
            }, tenantId(), childId);
    }

    // ==================== 内部：校验 / 权限 / 映射 ====================

    private void validateProfile(FocusChildBo bo, boolean create) {
        if (bo == null || StrUtil.isBlank(bo.getName())) {
            throw new ServiceException("姓名不能为空");
        }
        if (!GENDERS.contains(bo.getGender())) {
            throw new ServiceException("性别不合法");
        }
        if (bo.getBirthDate() == null) {
            throw new ServiceException("出生日期不能为空");
        }
        if (bo.getBirthDate().isAfter(LocalDate.now())) {
            throw new ServiceException("出生日期不能晚于今天");
        }
        if (StrUtil.isNotBlank(bo.getCertType()) && !CERT_TYPES.contains(bo.getCertType())) {
            throw new ServiceException("证件类型不合法");
        }
        normalizeTags(bo.getDisabilityTags());
        if (StrUtil.isNotBlank(bo.getRescueEligible()) && !RESCUE_ELIGIBLE.contains(bo.getRescueEligible())) {
            throw new ServiceException("救助资格不合法");
        }
        if (bo.getDeptId() == null) {
            throw new ServiceException("归属部门不能为空");
        }
        if (sysDeptMapper.selectById(bo.getDeptId()) == null) {
            throw new ServiceException("归属部门不存在");
        }
        if (create) {
            if (bo.getPrimaryUserId() == null) {
                throw new ServiceException("主责教师 / 治疗师不能为空");
            }
            if (sysUserMapper.selectById(bo.getPrimaryUserId()) == null) {
                throw new ServiceException("主责教师 / 治疗师不存在");
            }
        }
    }

    private String normalizeTags(String tags) {
        if (StrUtil.isBlank(tags)) {
            return null;
        }
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String part : tags.split("[,，]")) {
            String t = part.trim();
            if (t.isEmpty()) {
                continue;
            }
            if (!DISABILITY_TAGS.contains(t)) {
                throw new ServiceException("障碍类别标签不合法:" + t);
            }
            set.add(t);
        }
        return set.isEmpty() ? null : String.join(",", set);
    }

    /** 根据主责用户角色推断成员角色：focus_doctor→3 医师，therapist→2 治疗师，teacher→1 教师，其他→4 */
    private String inferMemberRole(Long userId) {
        try {
            List<String> roleKeys = jdbcTemplate.queryForList(
                "select r.role_key from sys_user_role ur join sys_role r on r.role_id = ur.role_id "
                    + "where ur.user_id = ? and r.del_flag = '0' and r.tenant_id = ?",
                String.class, userId, tenantId());
            return roleOfKeys(roleKeys);
        } catch (Exception e) {
            log.warn("推断成员角色失败 userId={}", userId, e);
        }
        return "4";
    }

    /** 角色标识 → 成员角色：focus_doctor→3 医师，therapist/therapy→2 治疗师，teacher→1 教师，其他→4 */
    private String roleOfKeys(Collection<String> roleKeys) {
        if (roleKeys == null) {
            return "4";
        }
        for (String key : roleKeys) {
            if (StrUtil.isBlank(key)) {
                continue;
            }
            if (key.contains("doctor")) {
                return "3";
            }
            if (key.contains("therapist") || key.contains("therapy")) {
                return "2";
            }
            if (key.contains("teacher")) {
                return "1";
            }
        }
        return "4";
    }

    @Override
    public FocusChildOptionsVo queryOptions() {
        FocusChildOptionsVo vo = new FocusChildOptionsVo();
        List<SysDept> depts = sysDeptMapper.selectList(Wrappers.<SysDept>lambdaQuery()
            .orderByAsc(SysDept::getParentId).orderByAsc(SysDept::getOrderNum).orderByAsc(SysDept::getDeptId));
        for (SysDept d : depts) {
            vo.getDepts().add(new FocusChildOptionsVo.DeptOption(d.getDeptId(), d.getDeptName(), d.getParentId()));
        }
        Map<Long, List<String>> roleKeysByUser = new HashMap<>();
        jdbcTemplate.query(
            "select ur.user_id as userId, r.role_key as roleKey from sys_user_role ur "
                + "join sys_role r on r.role_id = ur.role_id where r.del_flag = '0' and r.tenant_id = ?",
            rs -> {
                roleKeysByUser.computeIfAbsent(rs.getLong("userId"), k -> new ArrayList<>())
                    .add(rs.getString("roleKey"));
            }, tenantId());
        List<SysUser> users = sysUserMapper.selectList(Wrappers.<SysUser>lambdaQuery()
            .eq(SysUser::getStatus, "0").orderByAsc(SysUser::getUserId));
        for (SysUser u : users) {
            List<String> keys = roleKeysByUser.getOrDefault(u.getUserId(), List.of());
            vo.getUsers().add(new FocusChildOptionsVo.UserOption(u.getUserId(), u.getUserName(),
                StrUtil.blankToDefault(u.getNickName(), u.getUserName()), u.getDeptId(),
                roleOfKeys(keys), String.join(",", keys)));
        }
        return vo;
    }

    private FocusChild requireChild(Long id) {
        if (id == null) {
            throw new ServiceException("数据不存在", 404);
        }
        FocusChild child = baseMapper.selectById(id);
        if (child == null) {
            scopeService.recordDenied(id, "数据不存在或跨租户访问被拒绝");
            throw new ServiceException("数据不存在", 404);
        }
        return child;
    }

    private void assertEditable(FocusChild child) {
        if (STATUS_ARCHIVED.equals(child.getStatus())) {
            throw new ServiceException("已归档档案只读，不可修改", 40904);
        }
    }

    private ServiceException stateNotAllowed(String message) {
        return new ServiceException(message, 40904);
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户");
        }
        return t;
    }

    private String operatorName() {
        try {
            LoginUser user = LoginHelper.getLoginUser();
            if (user != null) {
                return StrUtil.blankToDefault(user.getNickname(), user.getUsername());
            }
        } catch (Exception ignored) {
            // 登录态缺失时使用占位
        }
        return "—";
    }

    private void auditAction(FocusChild child, String action, String reason) {
        auditAction(child, action, reason, null);
    }

    private void auditAction(FocusChild child, String action, String reason, Map<String, Object> extra) {
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("childNo", child.getChildNo());
        after.put("name", child.getName());
        after.put("action", action);
        if (reason != null) {
            after.put("reason", reason);
        }
        if (extra != null && !extra.isEmpty()) {
            after.putAll(extra);
        }
        auditRecorder.record(tenantId(), "child", action, "child", String.valueOf(child.getId()), child.getName(),
            null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    private FocusChildVo toVo(FocusChild c, Map<Long, String> deptNames, Map<Long, String> userNames) {
        FocusChildVo vo = BeanUtil.copyProperties(c, FocusChildVo.class);
        vo.setCertNoMask(maskCert(c.getCertNoEnc()));
        vo.setGuardianNameMask(maskName(c.getGuardianNameEnc()));
        vo.setGuardianPhoneMask(maskPhone(c.getGuardianPhoneEnc()));
        vo.setDeptName(c.getDeptId() == null ? null : deptNames.get(c.getDeptId()));
        vo.setPrimaryUserName(c.getPrimaryUserId() == null ? null : userNames.get(c.getPrimaryUserId()));
        return vo;
    }

    private List<FocusChildVo> convertList(List<FocusChild> records) {
        if (records == null || records.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> deptIds = records.stream().map(FocusChild::getDeptId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Set<Long> userIds = records.stream().map(FocusChild::getPrimaryUserId).filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> deptNames = deptNames(deptIds);
        Map<Long, String> userNames = userNames(userIds);
        return records.stream().map(c -> toVo(c, deptNames, userNames)).collect(Collectors.toList());
    }

    private Map<Long, String> deptNamesOf(FocusChild c) {
        return deptNames(c.getDeptId() == null ? Set.of() : Set.of(c.getDeptId()));
    }

    private Map<Long, String> userNamesOf(FocusChild c) {
        return userNames(c.getPrimaryUserId() == null ? Set.of() : Set.of(c.getPrimaryUserId()));
    }

    private Map<Long, String> deptNames(Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return map;
        }
        for (SysDept d : sysDeptMapper.selectByIds(ids)) {
            map.put(d.getDeptId(), d.getDeptName());
        }
        return map;
    }

    private Map<Long, String> userNames(Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return map;
        }
        for (SysUser u : sysUserMapper.selectByIds(ids)) {
            map.put(u.getUserId(), StrUtil.blankToDefault(u.getNickName(), u.getUserName()));
        }
        return map;
    }

    /** 审计摘要（脱敏，不含明文敏感字段） */
    private Map<String, Object> safeSummary(FocusChild c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("childNo", c.getChildNo());
        m.put("name", c.getName());
        m.put("gender", c.getGender());
        m.put("birthDate", str(c.getBirthDate()));
        m.put("certType", c.getCertType());
        m.put("certNoMask", maskCert(c.getCertNoEnc()));
        m.put("disabilityTags", c.getDisabilityTags());
        m.put("guardianNameMask", maskName(c.getGuardianNameEnc()));
        m.put("guardianRelation", c.getGuardianRelation());
        m.put("guardianPhoneMask", maskPhone(c.getGuardianPhoneEnc()));
        m.put("deptId", c.getDeptId());
        m.put("className", c.getClassName());
        m.put("primaryUserId", c.getPrimaryUserId());
        m.put("status", c.getStatus());
        m.put("consentStatus", c.getConsentStatus());
        m.put("rescueEligible", c.getRescueEligible());
        m.put("intakeDate", str(c.getIntakeDate()));
        m.put("source", c.getSource());
        m.put("closeReason", c.getCloseReason());
        m.put("closeTime", fmtDate(c.getCloseTime()));
        m.put("archiveTime", fmtDate(c.getArchiveTime()));
        m.put("remark", c.getRemark());
        return m;
    }

    private List<Map<String, Object>> memberBrief(List<FocusChildMember> rows) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (rows == null) {
            return list;
        }
        for (FocusChildMember m : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("userId", m.getUserId());
            item.put("memberRole", m.getMemberRole());
            item.put("isPrimary", m.getIsPrimary());
            item.put("remark", m.getRemark());
            list.add(item);
        }
        return list;
    }

    private String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private String fmtDate(Date d) {
        return d == null ? null : LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault()).format(DATE_TIME);
    }

    /** 证件号脱敏：前 3 位 + * + 后 4 位（长度 ≤7 全掩码） */
    static String maskCert(String v) {
        if (StrUtil.isBlank(v)) {
            return null;
        }
        int len = v.length();
        if (len <= 7) {
            return "*".repeat(len);
        }
        return v.substring(0, 3) + "*".repeat(len - 7) + v.substring(len - 4);
    }

    /** 手机号脱敏：前 3 位 + **** + 后 4 位 */
    static String maskPhone(String v) {
        if (StrUtil.isBlank(v)) {
            return null;
        }
        int len = v.length();
        if (len <= 7) {
            return "*".repeat(len);
        }
        return v.substring(0, 3) + "****" + v.substring(len - 4);
    }

    /** 姓名脱敏：保留首字，其余 * */
    static String maskName(String v) {
        if (StrUtil.isBlank(v)) {
            return null;
        }
        int len = v.length();
        if (len == 1) {
            return "*";
        }
        return v.substring(0, 1) + "*".repeat(len - 1);
    }
}