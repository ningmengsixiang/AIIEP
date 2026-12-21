package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusDataGrant;
import org.dromara.focus.domain.FocusReferral;
import org.dromara.focus.domain.bo.FocusDataGrantCreateBo;
import org.dromara.focus.domain.bo.FocusReferralBo;
import org.dromara.focus.domain.bo.FocusReferralCancelBo;
import org.dromara.focus.domain.bo.FocusReferralCompleteBo;
import org.dromara.focus.domain.bo.FocusReferralSaveBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.vo.FocusReferralVo;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusDataGrantMapper;
import org.dromara.focus.mapper.FocusReferralMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusDataGrantService;
import org.dromara.focus.service.IFocusReferralService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 转介与安置服务实现（F2.4 / T08）
 *
 * <p>状态机：1 已登记 → 2 已完成（转出可同步创建跨机构授权）/ 3 已取消；仅已登记可编辑 / 完成 / 取消。
 * 转介数据按 ChildScopeService 数据范围过滤（管理员全部、教师仅负责儿童）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FocusReferralServiceImpl implements IFocusReferralService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final List<String> DIRECTIONS = List.of("1", "2");
    private static final List<String> PLACEMENT_TYPES = List.of("1", "2", "3", "4", "5");
    private static final String CHILD_STATUS_ARCHIVED = "4";
    private static final String CHILD_STATUS_VOID = "0";

    private final FocusReferralMapper referralMapper;
    private final FocusChildMapper childMapper;
    private final FocusDataGrantMapper grantMapper;
    private final ChildScopeService scopeService;
    private final IFocusDataGrantService dataGrantService;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;

    // ==================== 列表 ====================

    @Override
    public TableDataInfo<FocusReferralVo> queryPageList(FocusReferralBo bo, PageQuery pageQuery) {
        FocusReferralBo q = bo == null ? new FocusReferralBo() : bo;
        List<Long> visible = scopeService.listVisibleChildIds();
        if (visible != null && visible.isEmpty()) {
            return emptyPage(pageQuery);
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
            Set<Long> nameIds = children.stream().map(FocusChild::getId).collect(Collectors.toSet());
            if (nameIds.isEmpty()) {
                return emptyPage(pageQuery);
            }
            if (childFilter == null) {
                childFilter = new ArrayList<>(nameIds);
            } else {
                childFilter.retainAll(nameIds);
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
            return emptyPage(pageQuery);
        }

        LambdaQueryWrapper<FocusReferral> lqw = Wrappers.lambdaQuery();
        lqw.in(childFilter != null, FocusReferral::getChildId, childFilter)
            .like(StrUtil.isNotBlank(q.getReferralNo()), FocusReferral::getReferralNo,
                StrUtil.trim(q.getReferralNo()))
            .eq(StrUtil.isNotBlank(q.getDirection()), FocusReferral::getDirection, q.getDirection())
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusReferral::getStatus, q.getStatus())
            .eq(StrUtil.isNotBlank(q.getPlacementType()), FocusReferral::getPlacementType, q.getPlacementType())
            .orderByDesc(FocusReferral::getReferralTime)
            .orderByDesc(FocusReferral::getId);
        Page<FocusReferral> page = referralMapper.selectPage(pageQuery.build(), lqw);

        Map<Long, FocusChild> childMap = loadChildren(page.getRecords());
        Map<Long, String> grantNoMap = loadGrantNos(page.getRecords());
        List<FocusReferralVo> vos = page.getRecords().stream()
            .map(r -> toVo(r, childMap.get(r.getChildId()), grantNoMap.get(r.getGrantId())))
            .collect(Collectors.toList());
        Page<FocusReferralVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    // ==================== 登记 / 修改 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(FocusReferralSaveBo bo) {
        String tenantId = tenantId();
        FocusChild child = requireChild(bo.getChildId());
        scopeService.assertAccess(child);
        assertChildReferable(child);
        Normalized n = validate(bo);

        FocusReferral entity = new FocusReferral();
        entity.setTenantId(tenantId);
        entity.setReferralNo(bizNoGenerator.nextReferralNo());
        entity.setChildId(child.getId());
        entity.setDirection(n.direction);
        entity.setFromOrg(n.fromOrg);
        entity.setToOrg(n.toOrg);
        entity.setPlacementType(n.placementType);
        entity.setReason(n.reason);
        entity.setMaterialsJson(n.materialsJson);
        entity.setReferralTime(bo.getReferralTime() == null ? new Date() : bo.getReferralTime());
        entity.setStatus(FocusConstants.REFERRAL_STATUS_REGISTERED);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        referralMapper.insert(entity);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("childId", child.getId());
        after.put("childNo", child.getChildNo());
        after.put("childName", child.getName());
        after.put("referralNo", entity.getReferralNo());
        after.put("direction", n.direction);
        after.put("fromOrg", n.fromOrg);
        after.put("toOrg", n.toOrg);
        after.put("placementType", n.placementType);
        after.put("referralTime", fmt(entity.getReferralTime()));
        after.put("status", entity.getStatus());
        auditRecorder.record(tenantId, "referral", "add", "referral", String.valueOf(entity.getId()),
            entity.getReferralNo(), null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void edit(FocusReferralSaveBo bo) {
        String tenantId = tenantId();
        if (bo.getId() == null) {
            throw new ServiceException("转介ID不能为空", 400);
        }
        FocusReferral record = requireReferral(bo.getId());
        if (!Objects.equals(record.getChildId(), bo.getChildId())) {
            throw new ServiceException("不允许修改关联儿童", 400);
        }
        FocusChild child = requireChild(record.getChildId());
        scopeService.assertAccess(child);
        if (!FocusConstants.REFERRAL_STATUS_REGISTERED.equals(record.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        }
        Normalized n = validate(bo);

        Map<String, Object> before = snapshot(record);
        record.setDirection(n.direction);
        record.setFromOrg(n.fromOrg);
        record.setToOrg(n.toOrg);
        record.setPlacementType(n.placementType);
        record.setReason(n.reason);
        record.setMaterialsJson(n.materialsJson);
        if (bo.getReferralTime() != null) {
            record.setReferralTime(bo.getReferralTime());
        }
        referralMapper.updateById(record);

        Map<String, Object> after = snapshot(record);
        auditRecorder.record(tenantId, "referral", "edit", "referral", String.valueOf(record.getId()),
            record.getReferralNo(), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 完成 / 取消 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long complete(Long id, FocusReferralCompleteBo bo) {
        String tenantId = tenantId();
        FocusReferral record = requireReferral(id);
        FocusChild child = requireChild(record.getChildId());
        scopeService.assertAccess(child);
        if (!FocusConstants.REFERRAL_STATUS_REGISTERED.equals(record.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        }
        FocusReferralCompleteBo body = bo == null ? new FocusReferralCompleteBo() : bo;
        Long grantId = record.getGrantId();
        String grantNo = null;
        if (Boolean.TRUE.equals(body.getCreateGrant())) {
            if (!FocusConstants.REFERRAL_DIRECTION_OUT.equals(record.getDirection())) {
                throw new ServiceException("仅转出转介可同时创建跨机构授权", 400);
            }
            FocusDataGrantCreateBo createBo = new FocusDataGrantCreateBo();
            createBo.setChildId(record.getChildId());
            createBo.setToTenantId(body.getToTenantId());
            createBo.setScopes(body.getScopes());
            createBo.setDays(body.getDays());
            String grantReason = StrUtil.isNotBlank(body.getGrantReason())
                ? body.getGrantReason().trim()
                : (record.getReason() == null ? null : StrUtil.subPre(record.getReason(), 200));
            createBo.setReason(grantReason);
            grantId = dataGrantService.create(createBo);
            FocusDataGrant grant = grantMapper.selectById(grantId);
            grantNo = grant == null ? null : grant.getGrantNo();
            record.setGrantId(grantId);
        }
        record.setStatus(FocusConstants.REFERRAL_STATUS_COMPLETED);
        referralMapper.updateById(record);

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("status", FocusConstants.REFERRAL_STATUS_REGISTERED);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("childId", child.getId());
        after.put("childNo", child.getChildNo());
        after.put("childName", child.getName());
        after.put("referralNo", record.getReferralNo());
        after.put("status", FocusConstants.REFERRAL_STATUS_COMPLETED);
        after.put("grantId", grantId);
        after.put("grantNo", grantNo);
        auditRecorder.record(tenantId, "referral", "complete", "referral", String.valueOf(record.getId()),
            record.getReferralNo(), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return grantId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, FocusReferralCancelBo bo) {
        String tenantId = tenantId();
        FocusReferral record = requireReferral(id);
        FocusChild child = requireChild(record.getChildId());
        scopeService.assertAccess(child);
        if (!FocusConstants.REFERRAL_STATUS_REGISTERED.equals(record.getStatus())) {
            throw FocusErrorCode.STATE_NOT_ALLOWED.exception();
        }
        String reason = bo == null ? null : StrUtil.trimToNull(bo.getReason());
        if (reason == null) {
            throw new ServiceException("取消原因不能为空", 400);
        }
        record.setStatus(FocusConstants.REFERRAL_STATUS_CANCELLED);
        referralMapper.updateById(record);

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("status", FocusConstants.REFERRAL_STATUS_REGISTERED);
        before.put("reason", record.getReason());
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("childId", child.getId());
        after.put("referralNo", record.getReferralNo());
        after.put("status", FocusConstants.REFERRAL_STATUS_CANCELLED);
        after.put("cancelReason", reason);
        auditRecorder.record(tenantId, "referral", "cancel", "referral", String.valueOf(record.getId()),
            record.getReferralNo(), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 内部工具 ====================

    private Normalized validate(FocusReferralSaveBo bo) {
        Normalized n = new Normalized();
        n.direction = StrUtil.trim(bo.getDirection());
        if (!DIRECTIONS.contains(n.direction)) {
            throw new ServiceException("转介方向不合法（1 转入 / 2 转出）", 400);
        }
        n.placementType = StrUtil.trimToNull(bo.getPlacementType());
        if (n.placementType != null && !PLACEMENT_TYPES.contains(n.placementType)) {
            throw new ServiceException("安置方式不合法（1 随班就读 / 2 特教学校 / 3 送教上门 / 4 康复机构 / 5 其他）", 400);
        }
        n.fromOrg = StrUtil.trimToNull(bo.getFromOrg());
        n.toOrg = StrUtil.trimToNull(bo.getToOrg());
        if (FocusConstants.REFERRAL_DIRECTION_OUT.equals(n.direction) && n.toOrg == null) {
            throw new ServiceException("转出转介须填写去向机构", 400);
        }
        if (FocusConstants.REFERRAL_DIRECTION_IN.equals(n.direction) && n.fromOrg == null) {
            throw new ServiceException("转入转介须填写来源机构", 400);
        }
        n.reason = StrUtil.trimToNull(bo.getReason());
        String materials = StrUtil.trimToNull(bo.getMaterialsJson());
        if (materials != null) {
            if (materials.length() > 2000) {
                throw new ServiceException("转介材料清单不能超过 2000 字", 400);
            }
            try {
                JSONUtil.parseArray(materials);
            } catch (Exception e) {
                throw new ServiceException("转介材料清单须为 JSON 数组，如 [\"诊断证明\",\"评估报告\"]", 400);
            }
        }
        n.materialsJson = materials;
        return n;
    }

    private void assertChildReferable(FocusChild child) {
        if (CHILD_STATUS_ARCHIVED.equals(child.getStatus())) {
            throw new ServiceException("已归档档案只读，不可登记转介", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
        if (CHILD_STATUS_VOID.equals(child.getStatus())) {
            throw new ServiceException("已作废档案不可登记转介", FocusErrorCode.STATE_NOT_ALLOWED.getCode());
        }
    }

    private FocusChild requireChild(Long id) {
        if (id == null) {
            throw new ServiceException("数据不存在", 404);
        }
        FocusChild child = childMapper.selectById(id);
        if (child == null) {
            scopeService.recordDenied(id, "数据不存在或跨租户访问被拒绝");
            throw new ServiceException("数据不存在", 404);
        }
        return child;
    }

    private FocusReferral requireReferral(Long id) {
        if (id == null) {
            throw new ServiceException("转介记录不存在", 404);
        }
        FocusReferral record = referralMapper.selectById(id);
        if (record == null) {
            throw new ServiceException("转介记录不存在", 404);
        }
        return record;
    }

    private Map<Long, FocusChild> loadChildren(List<FocusReferral> records) {
        if (CollUtil.isEmpty(records)) {
            return new LinkedHashMap<>();
        }
        Set<Long> ids = records.stream().map(FocusReferral::getChildId)
            .filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return childMapper.selectBatchIds(ids).stream()
            .collect(Collectors.toMap(FocusChild::getId, c -> c, (a, b) -> a));
    }

    private Map<Long, String> loadGrantNos(List<FocusReferral> records) {
        if (CollUtil.isEmpty(records)) {
            return new LinkedHashMap<>();
        }
        Set<Long> ids = records.stream().map(FocusReferral::getGrantId)
            .filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return new LinkedHashMap<>();
        }
        String tenantId = tenantId();
        return grantMapper.selectList(Wrappers.<FocusDataGrant>lambdaQuery()
                .in(FocusDataGrant::getId, ids)
                .eq(FocusDataGrant::getFromTenantId, tenantId))
            .stream().collect(Collectors.toMap(FocusDataGrant::getId, FocusDataGrant::getGrantNo, (a, b) -> a));
    }

    private FocusReferralVo toVo(FocusReferral r, FocusChild child, String grantNo) {
        FocusReferralVo vo = BeanUtil.copyProperties(r, FocusReferralVo.class);
        if (child != null) {
            vo.setChildNo(child.getChildNo());
            vo.setChildName(child.getName());
        }
        vo.setGrantNo(grantNo);
        return vo;
    }

    private Map<String, Object> snapshot(FocusReferral r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("childId", r.getChildId());
        m.put("direction", r.getDirection());
        m.put("fromOrg", r.getFromOrg());
        m.put("toOrg", r.getToOrg());
        m.put("placementType", r.getPlacementType());
        m.put("reason", r.getReason());
        m.put("materialsJson", r.getMaterialsJson());
        m.put("referralTime", fmt(r.getReferralTime()));
        m.put("status", r.getStatus());
        return m;
    }

    private TableDataInfo<FocusReferralVo> emptyPage(PageQuery pageQuery) {
        Page<?> origin = pageQuery.build();
        Page<FocusReferralVo> empty = new Page<>(origin.getCurrent(), origin.getSize(), 0);
        return TableDataInfo.build(empty);
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户");
        }
        return t;
    }

    private static String fmt(Date date) {
        return date == null ? null : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }

    private static String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private static final class Normalized {
        private String direction;
        private String fromOrg;
        private String materialsJson;
        private String placementType;
        private String reason;
        private String toOrg;
    }
}