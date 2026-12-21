package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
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
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusAssessTask;
import org.dromara.focus.domain.FocusAssessment;
import org.dromara.focus.domain.FocusAssessmentItem;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusThresholdVersion;
import org.dromara.focus.domain.bo.FocusAssessmentBo;
import org.dromara.focus.domain.bo.FocusAssessmentInvalidateBo;
import org.dromara.focus.domain.bo.FocusAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusAssessmentReviewBo;
import org.dromara.focus.domain.bo.FocusAssessmentStartBo;
import org.dromara.focus.domain.service.AssessmentScoringService;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.vo.FocusAssessmentCompareDimensionVo;
import org.dromara.focus.domain.vo.FocusAssessmentCompareSideVo;
import org.dromara.focus.domain.vo.FocusAssessmentCompareSummaryVo;
import org.dromara.focus.domain.vo.FocusAssessmentCompareVo;
import org.dromara.focus.domain.vo.FocusAssessmentDetailVo;
import org.dromara.focus.domain.vo.FocusAssessmentDimensionVo;
import org.dromara.focus.domain.vo.FocusAssessmentExportVo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusAssessmentObservationVo;
import org.dromara.focus.domain.vo.FocusAssessmentReferenceVo;
import org.dromara.focus.domain.vo.FocusAssessmentReportDimensionVo;
import org.dromara.focus.domain.vo.FocusAssessmentReportVo;
import org.dromara.focus.domain.vo.FocusAssessmentVo;
import org.dromara.focus.domain.vo.FocusAssessTaskVo;
import org.dromara.focus.domain.vo.FocusDimensionVo;
import org.dromara.focus.mapper.FocusAssessTaskMapper;
import org.dromara.focus.mapper.FocusAssessmentItemMapper;
import org.dromara.focus.mapper.FocusAssessmentMapper;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusThresholdVersionMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.BizNoGenerator;
import org.dromara.focus.service.IFocusAssessmentService;
import org.dromara.focus.service.IFocusConfigService;
import org.dromara.focus.service.support.AssessmentReportPdfBuilder;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysConfigService;
import org.dromara.system.service.ISysOssService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 评估聚合服务实现（F3.1–F3.9 / T11）。
 *
 * <p>状态机：发起（新建即 1 进行中）→ 明细录入（仅 1）→ 提交（1→2 待复核，校验各维度覆盖并计分）
 * → 复核（2→3 通过 / 2→1 退回）→ 作废（未被计划 / 报告引用，status=4 且软删除）。
 * 所有查询按儿童数据范围过滤（R11 / AC-12），关键操作写审计日志（module=assessment）。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusAssessmentServiceImpl implements IFocusAssessmentService {

    private static final int AUDIT_JSON_MAX = 2000;
    private static final String OBJ_TYPE = "assessment";
    private static final int EXPORT_URL_EXPIRE_SECONDS = 900;
    private static final BigDecimal STRENGTH_RATIO = new BigDecimal("80");
    private static final BigDecimal CONCERN_RATIO = new BigDecimal("60");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final FocusAssessmentMapper baseMapper;
    private final FocusAssessmentItemMapper itemMapper;
    private final FocusChildMapper childMapper;
    private final FocusAssessTaskMapper taskMapper;
    private final FocusDimensionMapper dimensionMapper;
    private final FocusThresholdVersionMapper thresholdVersionMapper;
    private final IFocusConfigService configService;
    private final ChildScopeService scopeService;
    private final ConsentGuard consentGuard;
    private final AuditRecorder auditRecorder;
    private final BizNoGenerator bizNoGenerator;
    private final AssessmentScoringService scoringService;
    private final ISysConfigService sysConfigService;
    private final ISysOssService sysOssService;
    private final AssessmentReportPdfBuilder reportPdfBuilder;
    private final JdbcTemplate jdbcTemplate;

    /** 演示数据开关（SDD：生产 false；AC-11 data_source=3 被拒 40030） */
    @Value("${focus.demo-enabled:false}")
    private boolean demoEnabled;

    // ==================== 列表 / 详情 ====================

    @Override
    public TableDataInfo<FocusAssessmentVo> queryPageList(FocusAssessmentBo bo, PageQuery pageQuery) {
        FocusAssessmentBo q = bo == null ? new FocusAssessmentBo() : bo;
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
                "select id from focus_child where tenant_id = ? and name like ?",
                Long.class, tenantId, "%" + childName + "%"));
            if (nameMatched.isEmpty()) {
                return emptyPage(pq);
            }
        }
        LambdaQueryWrapper<FocusAssessment> lqw = Wrappers.lambdaQuery();
        lqw.eq(FocusAssessment::getTenantId, tenantId)
            .like(StrUtil.isNotBlank(q.getAssessmentNo()), FocusAssessment::getAssessmentNo,
                StrUtil.trimToNull(q.getAssessmentNo()))
            .eq(q.getChildId() != null, FocusAssessment::getChildId, q.getChildId())
            .eq(StrUtil.isNotBlank(q.getAssessType()), FocusAssessment::getAssessType,
                StrUtil.trimToNull(q.getAssessType()))
            .eq(StrUtil.isNotBlank(q.getStatus()), FocusAssessment::getStatus,
                StrUtil.trimToNull(q.getStatus()));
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
                lqw.in(FocusAssessment::getChildId, visible);
            } else if (nameMatched != null) {
                lqw.in(FocusAssessment::getChildId, nameMatched);
            }
        }
        lqw.orderByDesc(FocusAssessment::getCreateTime).orderByDesc(FocusAssessment::getId);
        Page<FocusAssessment> page = baseMapper.selectPage(pq.build(), lqw);
        List<FocusAssessmentVo> vos = convertList(tenantId, page.getRecords());
        Page<FocusAssessmentVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return TableDataInfo.build(voPage);
    }

    @Override
    public FocusAssessmentDetailVo queryDetail(Long id) {
        FocusAssessment a = requireAssessment(id);
        assertAccess(a);
        String tenantId = tenantId();
        FocusAssessmentDetailVo vo = BeanUtil.copyProperties(a, FocusAssessmentDetailVo.class);
        vo.setDimScores(new LinkedHashMap<>());
        vo.setDimensions(new ArrayList<>());
        ChildInfo child = childMap(tenantId, List.of(a.getChildId())).get(a.getChildId());
        if (child != null) {
            vo.setChildNo(child.childNo());
            vo.setChildName(child.name());
            vo.setChildGender(child.gender());
            vo.setChildBirthDate(child.birthDate());
        }
        fillUserNames(tenantId, vo);
        FocusThresholdVersion threshold = a.getThresholdVersionId() == null ? null
            : thresholdVersionMapper.selectById(a.getThresholdVersionId());
        fillThresholdReader(vo, threshold);

        Map<String, BigDecimal> storedScores = parseDimScores(a.getDimScoresJson());
        vo.setDimScores(storedScores);

        List<FocusAssessmentItem> items = loadItems(a.getId());
        List<FocusDimensionVo> configDims = configService.queryDimensionList(null, null);
        Map<Long, FocusAssessTaskVo> taskVos = new HashMap<>();
        for (FocusDimensionVo dim : configDims) {
            for (FocusAssessTaskVo task : dim.getTasks()) {
                taskVos.put(task.getId(), task);
            }
        }
        Map<Long, String> recorderNames = userNames(tenantId, items.stream()
            .map(FocusAssessmentItem::getRecorderId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<String, FocusAssessmentDimensionVo> dimVos = new LinkedHashMap<>();
        for (FocusDimensionVo dim : configDims) {
            FocusAssessmentDimensionVo dv = new FocusAssessmentDimensionVo();
            dv.setDimensionCode(dim.getDimensionCode());
            dv.setDimensionName(dim.getDimensionName());
            dv.setDescription(dim.getDescription());
            dv.setSortOrder(dim.getSortOrder());
            dv.setScore(storedScores.get(dim.getDimensionCode()));
            dv.setTasks(dim.getTasks());
            dimVos.put(dim.getDimensionCode(), dv);
        }
        for (FocusAssessmentItem item : items) {
            FocusAssessmentDimensionVo dv = dimVos.get(item.getDimensionCode());
            if (dv == null) {
                dv = new FocusAssessmentDimensionVo();
                dv.setDimensionCode(item.getDimensionCode());
                dv.setDimensionName(item.getDimensionCode());
                dv.setSortOrder(Integer.MAX_VALUE);
                dv.setScore(storedScores.get(item.getDimensionCode()));
                dimVos.put(item.getDimensionCode(), dv);
            }
            dv.getItems().add(toItemVo(item, taskVos, recorderNames));
        }
        vo.setDimensions(new ArrayList<>(dimVos.values()));

        AssessmentScoringService.ScoreResult score = scoringService.score(a, items);
        vo.setThresholdRulesJson(threshold == null ? null : threshold.getRulesJson());
        vo.setThresholdCalibrated(score.calibrated() ? "1" : "0");
        if (StrUtil.isNotBlank(a.getDimScoresJson())) {
            vo.setDistributionLabel(score.distributionLabel());
        }
        if (FocusConstants.ASSESS_STATUS_DONE.equals(a.getStatus()) && score.calibrated()) {
            vo.setGradeLabel(score.gradeLabel());
        } else {
            vo.setGradeLabel(null);
        }
        return vo;
    }

    // ==================== 可引用评估（T14 / R03 / AC-04） ====================

    @Override
    public List<FocusAssessmentReferenceVo> listReferenceable(Long childId) {
        if (childId == null) {
            throw new ServiceException("请选择儿童", 400);
        }
        String tenantId = tenantId();
        FocusChild child = childMapper.selectOne(Wrappers.<FocusChild>lambdaQuery()
            .eq(FocusChild::getTenantId, tenantId)
            .eq(FocusChild::getId, childId));
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        scopeService.assertAccess(child);
        List<FocusAssessment> list = baseMapper.selectList(Wrappers.<FocusAssessment>lambdaQuery()
            .eq(FocusAssessment::getTenantId, tenantId)
            .eq(FocusAssessment::getChildId, childId)
            .eq(FocusAssessment::getStatus, FocusConstants.ASSESS_STATUS_DONE)
            .orderByDesc(FocusAssessment::getAssessDate)
            .orderByDesc(FocusAssessment::getReviewTime)
            .orderByDesc(FocusAssessment::getId));
        if (CollUtil.isEmpty(list)) {
            return new ArrayList<>();
        }
        Map<Long, String> assessorNames = userNames(tenantId, list.stream()
            .map(FocusAssessment::getAssessorId).filter(Objects::nonNull).collect(Collectors.toSet()));
        List<FocusAssessmentReferenceVo> result = new ArrayList<>();
        for (FocusAssessment a : list) {
            FocusAssessmentReferenceVo vo = new FocusAssessmentReferenceVo();
            vo.setId(a.getId());
            vo.setAssessmentNo(a.getAssessmentNo());
            vo.setAssessType(a.getAssessType());
            vo.setAssessDate(a.getAssessDate());
            vo.setAssessorId(a.getAssessorId());
            vo.setAssessorName(assessorNames.get(a.getAssessorId()));
            vo.setTotalScore(a.getTotalScore());
            vo.setStrengths(a.getStrengths());
            vo.setConcerns(a.getConcerns());
            vo.setDimScores(parseDimScores(a.getDimScoresJson()));
            vo.setFrameworkVersion(a.getFrameworkVersion());
            vo.setReviewComment(a.getReviewComment());
            vo.setSubmitTime(a.getSubmitTime() == null ? null
                : LocalDateTime.ofInstant(a.getSubmitTime().toInstant(), java.time.ZoneId.systemDefault()).format(DATE_TIME));
            vo.setReviewTime(a.getReviewTime() == null ? null
                : LocalDateTime.ofInstant(a.getReviewTime().toInstant(), java.time.ZoneId.systemDefault()).format(DATE_TIME));
            result.add(vo);
        }
        return result;
    }

    // ==================== 发起评估 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long start(FocusAssessmentStartBo bo) {
        String tenantId = tenantId();
        FocusChild child = childMapper.selectById(bo.getChildId());
        if (child == null) {
            scopeService.recordDenied(bo.getChildId(), "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        scopeService.assertAccess(child);
        if (!"1".equals(child.getStatus())) {
            throw new ServiceException("仅「在训」儿童可发起评估", 40904);
        }
        consentGuard.check(child.getId(), FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);
        String dataSource = StrUtil.blankToDefault(StrUtil.trimToNull(bo.getDataSource()),
            FocusConstants.DATA_SOURCE_MANUAL);
        if (FocusConstants.DATA_SOURCE_DEMO.equals(dataSource) && !demoEnabled) {
            throw FocusErrorCode.DEMO_DATA_FORBIDDEN.exception();
        }
        assertUserExists(tenantId, bo.getAssessorId(), "评估人不存在");
        Long active = baseMapper.selectCount(Wrappers.<FocusAssessment>lambdaQuery()
            .eq(FocusAssessment::getTenantId, tenantId)
            .eq(FocusAssessment::getChildId, child.getId())
            .eq(FocusAssessment::getAssessType, bo.getAssessType())
            .in(FocusAssessment::getStatus, FocusConstants.ASSESS_STATUS_IN_PROGRESS,
                FocusConstants.ASSESS_STATUS_REVIEW));
        if (active != null && active > 0) {
            throw FocusErrorCode.ASSESS_IN_PROGRESS.exception();
        }
        FocusThresholdVersion threshold = latestValidThreshold(tenantId);
        Date now = new Date();
        FocusAssessment entity = new FocusAssessment();
        entity.setTenantId(tenantId);
        entity.setAssessmentNo(bizNoGenerator.nextAssessmentNo());
        entity.setChildId(child.getId());
        entity.setAssessType(bo.getAssessType());
        entity.setAssessDate(bo.getAssessDate());
        entity.setAssessorId(bo.getAssessorId());
        entity.setStatus(FocusConstants.ASSESS_STATUS_IN_PROGRESS);
        entity.setThresholdVersionId(threshold == null ? null : threshold.getId());
        entity.setFrameworkVersion("v1");
        entity.setDataSource(dataSource);
        entity.setStartTime(now);
        entity.setRemark(StrUtil.trimToNull(bo.getRemark()));
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        baseMapper.insert(entity);

        Map<String, Object> after = assessmentSnapshot(entity, child.getName());
        after.put("dataSource", entity.getDataSource());
        auditRecorder.record(tenantId, OBJ_TYPE, "add", OBJ_TYPE, String.valueOf(entity.getId()),
            objectName(entity.getAssessmentNo(), child.getName()), null, truncateJson(JSONUtil.toJsonStr(after)),
            "1", null);
        return entity.getId();
    }

    // ==================== 明细录入 / 删除 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusAssessmentItemVo recordItem(Long id, FocusAssessmentItemBo bo) {
        String tenantId = tenantId();
        FocusAssessment a = requireAssessment(id);
        assertAccess(a);
        assertInProgress(a, "仅「进行中」评估可录入或修改明细");
        FocusAssessTask task = taskMapper.selectOne(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getId, bo.getTaskId())
            .eq(FocusAssessTask::getTenantId, tenantId));
        if (task == null) {
            throw new ServiceException("评估任务不存在", 404);
        }
        if ("1".equals(task.getStatus())) {
            throw new ServiceException("评估任务已停用，不可录入明细", 400);
        }
        String itemKey = StrUtil.trimToNull(bo.getItemKey());
        if (itemKey == null) {
            itemKey = generateItemKey(a.getId(), task);
        }
        FocusAssessmentItem existing = itemMapper.selectOne(Wrappers.<FocusAssessmentItem>lambdaQuery()
            .eq(FocusAssessmentItem::getAssessmentId, a.getId())
            .eq(FocusAssessmentItem::getItemKey, itemKey)
            .eq(FocusAssessmentItem::getTenantId, tenantId));
        FocusAssessmentItem item = existing == null ? new FocusAssessmentItem() : existing;
        Map<String, Object> before = existing == null ? null : itemSnapshot(existing, task);
        item.setTenantId(tenantId);
        item.setAssessmentId(a.getId());
        item.setDimensionCode(task.getDimensionCode());
        item.setTaskId(task.getId());
        item.setTaskVersion(task.getVersion());
        item.setItemKey(itemKey);
        item.setItemName(StrUtil.trim(bo.getItemName()));
        item.setResultLevel(bo.getResultLevel());
        item.setPromptLevel(StrUtil.blankToDefault(StrUtil.trimToNull(bo.getPromptLevel()), "0"));
        item.setReactionMs(bo.getReactionMs());
        item.setRounds(bo.getRounds());
        item.setScore(scoringService.itemScore(task, bo.getResultLevel()));
        item.setDataSource(StrUtil.blankToDefault(StrUtil.trimToNull(bo.getDataSource()),
            FocusConstants.DATA_SOURCE_MANUAL));
        item.setRecorderId(LoginHelper.getUserId());
        item.setRecordTime(new Date());
        item.setRemark(StrUtil.trimToNull(bo.getRemark()));
        if (existing == null) {
            itemMapper.insert(item);
        } else {
            itemMapper.updateById(item);
        }
        Map<String, Object> after = itemSnapshot(item, task);
        auditRecorder.record(tenantId, OBJ_TYPE, "edit", OBJ_TYPE, String.valueOf(a.getId()),
            StrUtil.subPre(a.getAssessmentNo(), 100), truncateJson(before == null ? null : JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);

        Map<Long, FocusAssessTaskVo> tasks = new HashMap<>();
        tasks.put(task.getId(), toTaskVo(task));
        Map<Long, String> recorderNames = userNames(tenantId,
            item.getRecorderId() == null ? Set.of() : Set.of(item.getRecorderId()));
        return toItemVo(item, tasks, recorderNames);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteItem(Long itemId) {
        String tenantId = tenantId();
        FocusAssessmentItem item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new ServiceException("评估明细不存在", 404);
        }
        FocusAssessment a = requireAssessment(item.getAssessmentId());
        assertAccess(a);
        assertInProgress(a, "仅「进行中」评估可删除明细");
        Map<String, Object> before = itemSnapshot(item, null);
        itemMapper.deleteById(itemId);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("deleted", true);
        after.put("itemId", itemId);
        after.put("itemKey", item.getItemKey());
        auditRecorder.record(tenantId, OBJ_TYPE, "edit", OBJ_TYPE, String.valueOf(a.getId()),
            StrUtil.subPre(a.getAssessmentNo(), 100), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 提交 / 复核 / 作废 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long id) {
        String tenantId = tenantId();
        FocusAssessment a = requireAssessment(id);
        assertAccess(a);
        assertInProgress(a, "仅「进行中」评估可提交复核");
        List<FocusDimension> dimensions = dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .orderByAsc(FocusDimension::getSortOrder)
            .orderByAsc(FocusDimension::getId));
        if (dimensions.isEmpty()) {
            throw new ServiceException("评估配置缺失，请先在配置中心维护评估维度与任务", 400);
        }
        List<FocusAssessmentItem> items = loadItems(a.getId());
        Set<String> coveredDims = items.stream()
            .filter(item -> AssessmentScoringService.isScorable(item.getResultLevel()))
            .map(FocusAssessmentItem::getDimensionCode)
            .collect(Collectors.toSet());
        List<String> missing = new ArrayList<>();
        for (FocusDimension dim : dimensions) {
            if (!coveredDims.contains(dim.getDimensionCode())) {
                missing.add(dim.getDimensionName() + "(" + dim.getDimensionCode() + ")");
            }
        }
        if (!missing.isEmpty()) {
            throw new ServiceException("以下维度尚未完成评估（需至少 1 条有效明细，未能完成请选结果等级 3）："
                + String.join("、", missing), 400);
        }
        AssessmentScoringService.ScoreResult score = scoringService.score(a, items);
        String dimScoresJson = JSONUtil.toJsonStr(score.dimScores());
        Date now = new Date();
        Map<String, Object> before = assessmentSnapshot(a, null);
        LambdaUpdateWrapper<FocusAssessment> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusAssessment::getId, a.getId())
            .eq(FocusAssessment::getTenantId, tenantId)
            .eq(FocusAssessment::getStatus, FocusConstants.ASSESS_STATUS_IN_PROGRESS)
            .set(FocusAssessment::getStatus, FocusConstants.ASSESS_STATUS_REVIEW)
            .set(FocusAssessment::getDimScoresJson, dimScoresJson)
            .set(FocusAssessment::getTotalScore, score.totalScore())
            .set(FocusAssessment::getSubmitTime, now)
            .set(FocusAssessment::getReviewerId, null)
            .set(FocusAssessment::getReviewComment, null)
            .set(FocusAssessment::getReviewTime, null)
            .set(FocusAssessment::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("评估状态已变化，请刷新后重试", 40904);
        }
        a.setStatus(FocusConstants.ASSESS_STATUS_REVIEW);
        a.setDimScoresJson(dimScoresJson);
        a.setTotalScore(score.totalScore());
        a.setSubmitTime(now);
        Map<String, Object> after = assessmentSnapshot(a, null);
        after.put("totalScore", score.totalScore());
        after.put("dimScores", score.dimScores());
        after.put("thresholdVersionId", a.getThresholdVersionId());
        after.put("thresholdCalibrated", score.calibrated() ? "1" : "0");
        after.put("distributionLabel", score.distributionLabel());
        after.put("gradeLabel", null);
        auditRecorder.record(tenantId, OBJ_TYPE, "submit", OBJ_TYPE, String.valueOf(a.getId()),
            StrUtil.subPre(a.getAssessmentNo(), 100), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, FocusAssessmentReviewBo bo) {
        String tenantId = tenantId();
        FocusAssessment a = requireAssessment(id);
        assertAccess(a);
        if (!FocusConstants.ASSESS_STATUS_REVIEW.equals(a.getStatus())) {
            throw new ServiceException("仅「待复核」评估可复核", 40904);
        }
        Long reviewerId = LoginHelper.getUserId();
        if (reviewerId == null) {
            throw new ServiceException("未获取到当前登录人，无法复核", 401);
        }
        boolean pass = Boolean.TRUE.equals(bo.getPass());
        String comment = StrUtil.trimToNull(bo.getComment());
        if (!pass && comment == null) {
            throw new ServiceException("退回修改须填写复核原因", 400);
        }
        if (pass && !selfReviewAllowed() && Objects.equals(reviewerId, a.getAssessorId())) {
            throw new ServiceException("复核人不能与评估人相同（当前机构未开启评估自审）", 400);
        }
        String newStatus = pass ? FocusConstants.ASSESS_STATUS_DONE : FocusConstants.ASSESS_STATUS_IN_PROGRESS;
        Date now = new Date();
        Map<String, Object> before = assessmentSnapshot(a, null);
        LambdaUpdateWrapper<FocusAssessment> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusAssessment::getId, a.getId())
            .eq(FocusAssessment::getTenantId, tenantId)
            .eq(FocusAssessment::getStatus, FocusConstants.ASSESS_STATUS_REVIEW)
            .set(FocusAssessment::getStatus, newStatus)
            .set(FocusAssessment::getReviewerId, reviewerId)
            .set(FocusAssessment::getReviewComment, comment)
            .set(FocusAssessment::getReviewTime, now)
            .set(FocusAssessment::getUpdateTime, now);
        int rows = baseMapper.update(null, uw);
        if (rows == 0) {
            throw new ServiceException("评估状态已变化，请刷新后重试", 40904);
        }
        a.setStatus(newStatus);
        a.setReviewerId(reviewerId);
        a.setReviewComment(comment);
        a.setReviewTime(now);
        Map<String, Object> after = assessmentSnapshot(a, null);
        after.put("pass", pass);
        after.put("comment", comment);
        after.put("reviewerId", reviewerId);
        auditRecorder.record(tenantId, OBJ_TYPE, "review", OBJ_TYPE, String.valueOf(a.getId()),
            StrUtil.subPre(a.getAssessmentNo(), 100), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void invalidate(Long id, FocusAssessmentInvalidateBo bo) {
        String tenantId = tenantId();
        FocusAssessment a = requireAssessment(id);
        assertAccess(a);
        String reason = StrUtil.trimToNull(bo == null ? null : bo.getReason());
        if (reason == null) {
            throw new ServiceException("作废原因不能为空", 400);
        }
        Long planRefs = jdbcTemplate.queryForObject(
            "select count(*) from focus_iep_plan where tenant_id = ? and del_flag = '0' "
                + "and source_assessment_id = ?", Long.class, tenantId, a.getId());
        Long reportRefs = jdbcTemplate.queryForObject(
            "select count(*) from focus_report where tenant_id = ? and del_flag = '0' "
                + "and assessment_ids is not null and concat(',', replace(assessment_ids, ' ', ''), ',') like ?",
            Long.class, tenantId, "%," + a.getId() + ",%");
        if ((planRefs != null && planRefs > 0) || (reportRefs != null && reportRefs > 0)) {
            throw new ServiceException("该评估已被计划或报告引用，不可作废", 40904);
        }
        Date now = new Date();
        Map<String, Object> before = assessmentSnapshot(a, null);
        LambdaUpdateWrapper<FocusAssessment> uw = Wrappers.lambdaUpdate();
        uw.eq(FocusAssessment::getId, a.getId())
            .eq(FocusAssessment::getTenantId, tenantId)
            .set(FocusAssessment::getStatus, FocusConstants.ASSESS_STATUS_VOID)
            .set(FocusAssessment::getDelFlag, FocusConstants.DEL_FLAG_DELETED)
            .set(FocusAssessment::getUpdateTime, now);
        baseMapper.update(null, uw);
        a.setStatus(FocusConstants.ASSESS_STATUS_VOID);
        a.setDelFlag(FocusConstants.DEL_FLAG_DELETED);
        Map<String, Object> after = assessmentSnapshot(a, null);
        after.put("reason", reason);
        auditRecorder.record(tenantId, OBJ_TYPE, "invalidate", OBJ_TYPE, String.valueOf(a.getId()),
            StrUtil.subPre(a.getAssessmentNo(), 100), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 报告 / 复评对比 / 导出（T12，F3.7 / F3.8） ====================

    @Override
    public FocusAssessmentReportVo queryReport(Long id) {
        FocusAssessment a = requireAssessment(id);
        assertAccess(a);
        assertDone(a, "仅「已完成」评估可查看评估报告");
        return buildReport(a, tenantId());
    }

    @Override
    public FocusAssessmentCompareVo compare(Long baseId, Long targetId) {
        if (baseId == null || targetId == null) {
            throw new ServiceException("请选择要对比的两次评估", 400);
        }
        if (Objects.equals(baseId, targetId)) {
            throw new ServiceException("请选择两次不同的评估进行对比", 400);
        }
        FocusAssessment base = requireAssessment(baseId);
        assertAccess(base);
        FocusAssessment target = requireAssessment(targetId);
        assertAccess(target);
        if (!Objects.equals(base.getChildId(), target.getChildId())) {
            throw new ServiceException("仅支持对比同一儿童的两次评估", 400);
        }
        if (!FocusConstants.ASSESS_STATUS_DONE.equals(base.getStatus())
            || !FocusConstants.ASSESS_STATUS_DONE.equals(target.getStatus())) {
            throw new ServiceException("仅「已完成」评估可参与复评对比", 40904);
        }
        String baseVersion = StrUtil.blankToDefault(base.getFrameworkVersion(), "v1");
        String targetVersion = StrUtil.blankToDefault(target.getFrameworkVersion(), "v1");
        if (!baseVersion.equals(targetVersion)) {
            throw new ServiceException("仅支持同评估框架版本的两次评估对比", 400);
        }
        return buildCompare(base, target, baseVersion, tenantId());
    }

    @Override
    public FocusAssessmentExportVo exportReport(Long id) {
        FocusAssessment a = requireAssessment(id);
        assertAccess(a);
        assertDone(a, "仅「已完成」评估可导出评估报告");
        String tenantId = tenantId();
        FocusAssessmentReportVo report = buildReport(a, tenantId);
        String exportedAt = LocalDateTime.now().format(DATE_TIME);
        String operator = operatorName();
        String watermark = buildReportWatermark(tenantId, operator, exportedAt);
        File dir = null;
        File pdfFile = null;
        try {
            byte[] pdf = reportPdfBuilder.buildPdf(report, watermark);
            dir = Files.createTempDirectory("focus-assessment-report-").toFile();
            pdfFile = new File(dir, "assessment-report-" + StrUtil.blankToDefault(a.getAssessmentNo(), String.valueOf(id)) + ".pdf");
            Files.write(pdfFile.toPath(), pdf);
            SysOssVo oss = sysOssService.upload(pdfFile);
            String url = OssFactory.instance().createPresignedGetUrl(oss.getFileName(),
                Duration.ofSeconds(EXPORT_URL_EXPIRE_SECONDS));
            FocusAssessmentExportVo vo = new FocusAssessmentExportVo();
            vo.setOssId(oss.getOssId());
            vo.setFileName(oss.getOriginalName());
            vo.setUrl(url);
            vo.setExpireSeconds(EXPORT_URL_EXPIRE_SECONDS);
            vo.setWatermark(watermark);
            vo.setExportedAt(new Date());

            Map<String, Object> after = new LinkedHashMap<>();
            after.put("assessmentId", a.getId());
            after.put("assessmentNo", a.getAssessmentNo());
            after.put("ossId", oss.getOssId());
            after.put("fileName", oss.getOriginalName());
            after.put("watermark", watermark);
            after.put("expireSeconds", EXPORT_URL_EXPIRE_SECONDS);
            ChildInfo child = childMap(tenantId, List.of(a.getChildId())).get(a.getChildId());
            auditRecorder.record(tenantId, OBJ_TYPE, "export", OBJ_TYPE, String.valueOf(a.getId()),
                objectName(a.getAssessmentNo(), child == null ? null : child.name()), null,
                truncateJson(JSONUtil.toJsonStr(after)), "1", null);
            return vo;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("评估报告导出失败 assessmentId={}", id, e);
            throw new ServiceException("评估报告导出失败：" + e.getMessage());
        } finally {
            if (pdfFile != null && pdfFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                pdfFile.delete();
            }
            if (dir != null && dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.delete();
            }
        }
    }

    private void assertDone(FocusAssessment a, String message) {
        if (!FocusConstants.ASSESS_STATUS_DONE.equals(a.getStatus())) {
            throw new ServiceException(message, 40904);
        }
    }

    private FocusAssessmentReportVo buildReport(FocusAssessment a, String tenantId) {
        List<FocusDimension> dimensions = loadDimensions(tenantId);
        List<FocusAssessTask> tasks = loadTasks(tenantId);
        List<FocusAssessmentItem> items = loadItems(a.getId());
        Map<String, BigDecimal> scores = parseDimScores(a.getDimScoresJson());
        Map<String, List<FocusAssessTask>> tasksByDim = tasks.stream()
            .filter(t -> StrUtil.isNotBlank(t.getDimensionCode()))
            .collect(Collectors.groupingBy(FocusAssessTask::getDimensionCode));
        Map<Long, String> recorderNames = userNames(tenantId, items.stream()
            .map(FocusAssessmentItem::getRecorderId).filter(Objects::nonNull).collect(Collectors.toSet()));

        FocusAssessmentReportVo vo = new FocusAssessmentReportVo();
        vo.setAssessmentId(a.getId());
        vo.setAssessmentNo(a.getAssessmentNo());
        vo.setAssessType(a.getAssessType());
        vo.setAssessDate(a.getAssessDate());
        vo.setFrameworkVersion(StrUtil.blankToDefault(a.getFrameworkVersion(), "v1"));
        vo.setStatus(a.getStatus());
        vo.setSubmitTime(a.getSubmitTime());
        vo.setReviewTime(a.getReviewTime());
        vo.setReviewComment(a.getReviewComment());

        ChildInfo child = childMap(tenantId, List.of(a.getChildId())).get(a.getChildId());
        if (child != null) {
            vo.setChildId(child.id());
            vo.setChildNo(child.childNo());
            vo.setChildNameMask(maskName(child.name()));
            vo.setChildGender(child.gender());
            vo.setChildBirthDate(child.birthDate());
        } else {
            vo.setChildId(a.getChildId());
        }
        Set<Long> userIds = new LinkedHashSet<>();
        if (a.getAssessorId() != null) {
            userIds.add(a.getAssessorId());
        }
        if (a.getReviewerId() != null) {
            userIds.add(a.getReviewerId());
        }
        Map<Long, String> users = userNames(tenantId, userIds);
        vo.setAssessorName(users.get(a.getAssessorId()));
        vo.setReviewerName(users.get(a.getReviewerId()));

        FocusThresholdVersion threshold = a.getThresholdVersionId() == null ? null
            : thresholdVersionMapper.selectById(a.getThresholdVersionId());
        vo.setThresholdVersionId(a.getThresholdVersionId());
        if (threshold != null) {
            vo.setThresholdVersionCode(threshold.getVersionCode());
            vo.setThresholdVersionName(threshold.getVersionName());
            vo.setThresholdCalibrated("1".equals(threshold.getCalibrated()) ? "1" : "0");
        } else {
            vo.setThresholdCalibrated("0");
        }
        AssessmentScoringService.ScoreResult scoreResult = scoringService.score(a, items);
        vo.setTotalScore(a.getTotalScore() == null ? scoreResult.totalScore() : a.getTotalScore());
        vo.setDistributionLabel(scoreResult.distributionLabel());
        vo.setGradeLabel(scoreResult.calibrated() ? scoreResult.distributionLabel() : null);

        Map<String, String> dimNames = new LinkedHashMap<>();
        for (FocusDimension d : dimensions) {
            dimNames.put(d.getDimensionCode(), d.getDimensionName());
        }
        List<FocusAssessmentReportDimensionVo> dimVos = new ArrayList<>();
        for (FocusDimension dim : dimensions) {
            dimVos.add(buildReportDimension(dim.getDimensionCode(), dim.getDimensionName(), dim.getDescription(),
                dim.getSortOrder(), scores, tasksByDim.get(dim.getDimensionCode()), items));
        }
        int extraOrder = dimensions.size();
        Set<String> seen = new LinkedHashSet<>(dimNames.keySet());
        Set<String> extraCodes = new LinkedHashSet<>();
        extraCodes.addAll(scores.keySet());
        for (FocusAssessmentItem item : items) {
            if (StrUtil.isNotBlank(item.getDimensionCode())) {
                extraCodes.add(item.getDimensionCode());
            }
        }
        for (String code : extraCodes) {
            if (seen.add(code)) {
                extraOrder++;
                dimVos.add(buildReportDimension(code, code, null, extraOrder, scores, tasksByDim.get(code), items));
            }
        }
        vo.setDimensions(dimVos);

        vo.setStrengths(StrUtil.isNotBlank(a.getStrengths()) ? a.getStrengths().trim() : deriveStrengths(dimVos));
        vo.setConcerns(StrUtil.isNotBlank(a.getConcerns()) ? a.getConcerns().trim() : deriveConcerns(dimVos));
        vo.setObservationNote(StrUtil.isBlank(a.getObservationNote()) ? null : a.getObservationNote().trim());

        List<FocusAssessmentObservationVo> observations = new ArrayList<>();
        for (FocusAssessmentItem item : items) {
            if (StrUtil.isBlank(item.getRemark())) {
                continue;
            }
            FocusAssessmentObservationVo obs = new FocusAssessmentObservationVo();
            obs.setDimensionCode(item.getDimensionCode());
            obs.setDimensionName(dimNames.getOrDefault(item.getDimensionCode(), item.getDimensionCode()));
            obs.setItemKey(item.getItemKey());
            obs.setItemName(item.getItemName());
            obs.setResultLevel(item.getResultLevel());
            obs.setDataSource(item.getDataSource());
            obs.setDataSourceLabel(dataSourceLabel(item.getDataSource()));
            obs.setRemark(item.getRemark().trim());
            obs.setRecorderName(recorderNames.get(item.getRecorderId()));
            obs.setRecordTime(item.getRecordTime());
            observations.add(obs);
        }
        vo.setObservations(observations);

        vo.setDataSource(a.getDataSource());
        vo.setDataSourceLabel(dataSourceLabel(a.getDataSource()));
        Set<String> legend = new LinkedHashSet<>();
        if (StrUtil.isNotBlank(a.getDataSource())) {
            legend.add(dataSourceLabel(a.getDataSource()));
        }
        for (FocusAssessmentItem item : items) {
            if (StrUtil.isNotBlank(item.getDataSource())) {
                legend.add(dataSourceLabel(item.getDataSource()));
            }
        }
        vo.setDataSourceLegend(new ArrayList<>(legend));
        vo.setDisclaimer(FocusConstants.ASSESS_DISCLAIMER);
        vo.setGeneratedAt(new Date());
        return vo;
    }

    private FocusAssessmentReportDimensionVo buildReportDimension(String code, String name, String description,
                                                                   Integer sortOrder, Map<String, BigDecimal> scores,
                                                                   List<FocusAssessTask> dimTasks,
                                                                   List<FocusAssessmentItem> items) {
        FocusAssessmentReportDimensionVo d = new FocusAssessmentReportDimensionVo();
        d.setDimensionCode(code);
        d.setDimensionName(name);
        d.setDescription(description);
        d.setSortOrder(sortOrder);
        BigDecimal maxScore = BigDecimal.ZERO;
        if (dimTasks != null) {
            for (FocusAssessTask task : dimTasks) {
                if (task.getWeight() != null) {
                    maxScore = maxScore.add(task.getWeight());
                }
            }
        }
        maxScore = maxScore.setScale(2, RoundingMode.HALF_UP);
        d.setMaxScore(maxScore);
        BigDecimal score = scores.get(code);
        d.setScore(score);
        boolean evaluated = score != null;
        d.setEvaluated(evaluated);
        if (evaluated && maxScore.signum() > 0) {
            d.setRatio(score.multiply(new BigDecimal("100")).divide(maxScore, 2, RoundingMode.HALF_UP));
        }
        int itemCount = 0;
        int independent = 0;
        int prompted = 0;
        int failed = 0;
        int notEvaluated = 0;
        for (FocusAssessmentItem item : items) {
            if (!Objects.equals(code, item.getDimensionCode())) {
                continue;
            }
            itemCount++;
            if ("1".equals(item.getResultLevel())) {
                independent++;
            } else if ("2".equals(item.getResultLevel())) {
                prompted++;
            } else if ("3".equals(item.getResultLevel())) {
                failed++;
            } else if ("4".equals(item.getResultLevel())) {
                notEvaluated++;
            }
        }
        d.setItemCount(itemCount);
        d.setIndependentCount(independent);
        d.setPromptedCount(prompted);
        d.setFailedCount(failed);
        d.setNotEvaluatedCount(notEvaluated);
        return d;
    }

    private String deriveStrengths(List<FocusAssessmentReportDimensionVo> dims) {
        List<FocusAssessmentReportDimensionVo> stable = dims.stream()
            .filter(d -> Boolean.TRUE.equals(d.getEvaluated()) && d.getRatio() != null
                && d.getRatio().compareTo(STRENGTH_RATIO) >= 0)
            .sorted(Comparator.comparing(FocusAssessmentReportDimensionVo::getRatio).reversed())
            .limit(3).collect(Collectors.toList());
        if (stable.isEmpty()) {
            return "暂未识别相对稳定维度，建议结合专业观察综合判断";
        }
        return "相对稳定维度：" + stable.stream().map(this::dimScoreText).collect(Collectors.joining("、"));
    }

    private String deriveConcerns(List<FocusAssessmentReportDimensionVo> dims) {
        List<FocusAssessmentReportDimensionVo> support = dims.stream()
            .filter(d -> Boolean.TRUE.equals(d.getEvaluated()) && d.getRatio() != null
                && d.getRatio().compareTo(CONCERN_RATIO) < 0)
            .sorted(Comparator.comparing(FocusAssessmentReportDimensionVo::getRatio))
            .limit(3).collect(Collectors.toList());
        if (support.isEmpty()) {
            return "暂未识别需重点关注维度，建议持续观察";
        }
        return "建议关注维度：" + support.stream().map(this::dimScoreText).collect(Collectors.joining("、"));
    }

    private String dimScoreText(FocusAssessmentReportDimensionVo d) {
        return d.getDimensionName() + "（" + d.getScore().setScale(2, RoundingMode.HALF_UP).toPlainString()
            + "/" + d.getMaxScore().toPlainString() + "）";
    }

    private FocusAssessmentCompareVo buildCompare(FocusAssessment base, FocusAssessment target,
                                                   String frameworkVersion, String tenantId) {
        List<FocusDimension> dimensions = loadDimensions(tenantId);
        List<FocusAssessTask> tasks = loadTasks(tenantId);
        List<FocusAssessmentItem> baseItems = loadItems(base.getId());
        List<FocusAssessmentItem> targetItems = loadItems(target.getId());
        Map<String, BigDecimal> baseScores = parseDimScores(base.getDimScoresJson());
        Map<String, BigDecimal> targetScores = parseDimScores(target.getDimScoresJson());

        Map<String, BigDecimal> maxScoreMap = new HashMap<>();
        for (FocusAssessTask task : tasks) {
            if (StrUtil.isBlank(task.getDimensionCode())) {
                continue;
            }
            BigDecimal w = task.getWeight() == null ? BigDecimal.ZERO : task.getWeight();
            maxScoreMap.merge(task.getDimensionCode(), w, BigDecimal::add);
        }
        FocusAssessmentCompareVo vo = new FocusAssessmentCompareVo();
        ChildInfo child = childMap(tenantId, List.of(base.getChildId())).get(base.getChildId());
        if (child != null) {
            vo.setChildId(child.id());
            vo.setChildNo(child.childNo());
            vo.setChildNameMask(maskName(child.name()));
        } else {
            vo.setChildId(base.getChildId());
        }
        vo.setFrameworkVersion(frameworkVersion);
        vo.setBase(buildCompareSide(base, baseItems, tenantId));
        vo.setTarget(buildCompareSide(target, targetItems, tenantId));

        List<FocusAssessmentCompareDimensionVo> rows = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (FocusDimension dim : dimensions) {
            seen.add(dim.getDimensionCode());
            rows.add(buildCompareDimension(dim.getDimensionCode(), dim.getDimensionName(), dim.getSortOrder(),
                baseScores, targetScores, maxScoreMap));
        }
        int extraOrder = dimensions.size();
        Set<String> extraCodes = new LinkedHashSet<>();
        extraCodes.addAll(baseScores.keySet());
        extraCodes.addAll(targetScores.keySet());
        for (String code : extraCodes) {
            if (seen.add(code)) {
                extraOrder++;
                rows.add(buildCompareDimension(code, code, extraOrder, baseScores, targetScores, maxScoreMap));
            }
        }
        vo.setDimensions(rows);

        FocusAssessmentCompareSummaryVo summary = new FocusAssessmentCompareSummaryVo();
        int improved = 0;
        int flat = 0;
        int declined = 0;
        int notEvaluated = 0;
        for (FocusAssessmentCompareDimensionVo row : rows) {
            if ("提高".equals(row.getTrend())) {
                improved++;
            } else if ("持平".equals(row.getTrend())) {
                flat++;
            } else if ("下降".equals(row.getTrend())) {
                declined++;
            } else {
                notEvaluated++;
            }
        }
        summary.setDimensionCount(rows.size());
        summary.setImprovedCount(improved);
        summary.setFlatCount(flat);
        summary.setDeclinedCount(declined);
        summary.setNotEvaluatedCount(notEvaluated);
        summary.setBaseTotalScore(base.getTotalScore());
        summary.setTargetTotalScore(target.getTotalScore());
        if (base.getTotalScore() != null && target.getTotalScore() != null) {
            BigDecimal totalDelta = target.getTotalScore().subtract(base.getTotalScore())
                .setScale(2, RoundingMode.HALF_UP);
            summary.setTotalDelta(totalDelta);
            summary.setTotalTrend(trendOf(totalDelta));
        } else {
            summary.setTotalDelta(null);
            summary.setTotalTrend("未评估");
        }
        vo.setSummary(summary);
        vo.setDisclaimer(FocusConstants.ASSESS_DISCLAIMER);
        vo.setGeneratedAt(new Date());
        return vo;
    }

    private FocusAssessmentCompareDimensionVo buildCompareDimension(String code, String name, Integer sortOrder,
                                                                    Map<String, BigDecimal> baseScores,
                                                                    Map<String, BigDecimal> targetScores,
                                                                    Map<String, BigDecimal> maxScoreMap) {
        FocusAssessmentCompareDimensionVo row = new FocusAssessmentCompareDimensionVo();
        row.setDimensionCode(code);
        row.setDimensionName(name);
        row.setSortOrder(sortOrder);
        BigDecimal baseScore = baseScores.get(code);
        BigDecimal targetScore = targetScores.get(code);
        boolean baseEvaluated = baseScore != null;
        boolean targetEvaluated = targetScore != null;
        row.setBaseEvaluated(baseEvaluated);
        row.setTargetEvaluated(targetEvaluated);
        row.setBaseScore(baseEvaluated ? baseScore.setScale(2, RoundingMode.HALF_UP) : null);
        row.setTargetScore(targetEvaluated ? targetScore.setScale(2, RoundingMode.HALF_UP) : null);
        BigDecimal maxScore = maxScoreMap.get(code);
        row.setMaxScore(maxScore == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            : maxScore.setScale(2, RoundingMode.HALF_UP));
        row.setBaseText(baseEvaluated ? baseScore.setScale(2, RoundingMode.HALF_UP).toPlainString() : "未评估");
        row.setTargetText(targetEvaluated ? targetScore.setScale(2, RoundingMode.HALF_UP).toPlainString() : "未评估");
        if (baseEvaluated && targetEvaluated) {
            BigDecimal delta = targetScore.subtract(baseScore).setScale(2, RoundingMode.HALF_UP);
            row.setDelta(delta);
            row.setTrend(trendOf(delta));
            row.setDeltaText(delta.signum() > 0 ? "+" + delta.toPlainString() : delta.toPlainString());
        } else {
            row.setDelta(null);
            row.setTrend("未评估");
            row.setDeltaText("未评估");
        }
        return row;
    }

    private FocusAssessmentCompareSideVo buildCompareSide(FocusAssessment a, List<FocusAssessmentItem> items,
                                                           String tenantId) {
        FocusAssessmentCompareSideVo side = new FocusAssessmentCompareSideVo();
        side.setId(a.getId());
        side.setAssessmentNo(a.getAssessmentNo());
        side.setAssessType(a.getAssessType());
        side.setAssessDate(a.getAssessDate());
        side.setFrameworkVersion(StrUtil.blankToDefault(a.getFrameworkVersion(), "v1"));
        side.setTotalScore(a.getTotalScore());
        side.setAssessorId(a.getAssessorId());
        side.setReviewerId(a.getReviewerId());
        side.setReviewTime(a.getReviewTime());
        side.setThresholdVersionId(a.getThresholdVersionId());
        Set<Long> userIds = new LinkedHashSet<>();
        if (a.getAssessorId() != null) {
            userIds.add(a.getAssessorId());
        }
        if (a.getReviewerId() != null) {
            userIds.add(a.getReviewerId());
        }
        Map<Long, String> users = userNames(tenantId, userIds);
        side.setAssessorName(users.get(a.getAssessorId()));
        side.setReviewerName(users.get(a.getReviewerId()));
        FocusThresholdVersion threshold = a.getThresholdVersionId() == null ? null
            : thresholdVersionMapper.selectById(a.getThresholdVersionId());
        if (threshold != null) {
            side.setThresholdVersionCode(threshold.getVersionCode());
            side.setThresholdVersionName(threshold.getVersionName());
            side.setThresholdCalibrated("1".equals(threshold.getCalibrated()) ? "1" : "0");
        } else {
            side.setThresholdCalibrated("0");
        }
        AssessmentScoringService.ScoreResult scoreResult = scoringService.score(a, items);
        side.setDistributionLabel(scoreResult.distributionLabel());
        side.setGradeLabel(scoreResult.calibrated() ? scoreResult.distributionLabel() : null);
        side.setDataSource(a.getDataSource());
        side.setDataSourceLabel(dataSourceLabel(a.getDataSource()));
        return side;
    }

    private String trendOf(BigDecimal delta) {
        if (delta == null) {
            return "未评估";
        }
        int sign = delta.signum();
        return sign > 0 ? "提高" : sign < 0 ? "下降" : "持平";
    }

    private String buildReportWatermark(String tenantId, String operator, String exportedAt) {
        String orgName = jdbcTemplate.query(
            "select org_name from focus_org_profile where tenant_id = ? limit 1",
            rs -> rs.next() ? rs.getString(1) : null, tenantId);
        String safeOrg = StrUtil.blankToDefault(orgName, "AI-IEP");
        String template = null;
        try {
            template = sysConfigService.selectConfigByKey(FocusConstants.CONFIG_REPORT_WATERMARK);
        } catch (Exception e) {
            log.warn("读取参数 {} 失败，使用默认水印模板", FocusConstants.CONFIG_REPORT_WATERMARK, e);
        }
        String wm = StrUtil.blankToDefault(template, FocusConstants.DEFAULT_REPORT_WATERMARK)
            .replace("{orgName}", safeOrg)
            .replace("{operator}", StrUtil.blankToDefault(operator, "—"))
            .replace("{date}", exportedAt);
        if (!wm.contains("AI-IEP")) {
            wm = wm + " | AI-IEP";
        }
        return wm;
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

    private List<FocusDimension> loadDimensions(String tenantId) {
        return dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .orderByAsc(FocusDimension::getSortOrder)
            .orderByAsc(FocusDimension::getId));
    }

    private List<FocusAssessTask> loadTasks(String tenantId) {
        return taskMapper.selectList(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getTenantId, tenantId)
            .orderByAsc(FocusAssessTask::getSortOrder)
            .orderByAsc(FocusAssessTask::getId));
    }

    private String dataSourceLabel(String dataSource) {
        if (dataSource == null) {
            return null;
        }
        return switch (dataSource) {
            case FocusConstants.DATA_SOURCE_REAL -> "设备采集";
            case FocusConstants.DATA_SOURCE_MANUAL -> "专业观察";
            case FocusConstants.DATA_SOURCE_DEMO -> "模拟数据";
            default -> dataSource;
        };
    }

    /** 姓名脱敏：保留首字，其余 *（与儿童档案一致） */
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

    // ==================== 私有辅助 ====================

    private FocusAssessment requireAssessment(Long id) {
        if (id == null) {
            throw new ServiceException("评估ID不能为空", 400);
        }
        FocusAssessment a = baseMapper.selectById(id);
        if (a == null) {
            throw new ServiceException("评估不存在", 404);
        }
        return a;
    }

    private void assertAccess(FocusAssessment assessment) {
        String tenantId = tenantId();
        Long childId = assessment.getChildId();
        Integer exists = jdbcTemplate.queryForObject(
            "select count(*) from focus_child where tenant_id = ? and id = ?", Integer.class, tenantId, childId);
        if (exists == null || exists == 0) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        FocusChild child = childMapper.selectById(childId);
        if (child == null) {
            child = new FocusChild();
            child.setId(childId);
            child.setTenantId(tenantId);
        }
        scopeService.assertAccess(child);
    }

    private void assertInProgress(FocusAssessment a, String message) {
        if (!FocusConstants.ASSESS_STATUS_IN_PROGRESS.equals(a.getStatus())) {
            throw new ServiceException(message, 40904);
        }
    }

    private List<FocusAssessmentItem> loadItems(Long assessmentId) {
        return itemMapper.selectList(Wrappers.<FocusAssessmentItem>lambdaQuery()
            .eq(FocusAssessmentItem::getAssessmentId, assessmentId)
            .eq(FocusAssessmentItem::getTenantId, tenantId())
            .orderByAsc(FocusAssessmentItem::getId));
    }

    private String generateItemKey(Long assessmentId, FocusAssessTask task) {
        String prefix = task.getTaskCode() + ":";
        int seq = 1;
        while (true) {
            String candidate = prefix + String.format("%03d", seq);
            Long exists = itemMapper.selectCount(Wrappers.<FocusAssessmentItem>lambdaQuery()
                .eq(FocusAssessmentItem::getAssessmentId, assessmentId)
                .eq(FocusAssessmentItem::getItemKey, candidate));
            if (exists == null || exists == 0) {
                return candidate;
            }
            seq++;
        }
    }

    private FocusThresholdVersion latestValidThreshold(String tenantId) {
        List<FocusThresholdVersion> list = thresholdVersionMapper.selectList(
            Wrappers.<FocusThresholdVersion>lambdaQuery()
                .eq(FocusThresholdVersion::getTenantId, tenantId)
                .eq(FocusThresholdVersion::getStatus, "0")
                .orderByDesc(FocusThresholdVersion::getCreateTime)
                .orderByDesc(FocusThresholdVersion::getId));
        return list.isEmpty() ? null : list.get(0);
    }

    private void assertUserExists(String tenantId, Long userId, String message) {
        if (userId == null) {
            throw new ServiceException(message, 400);
        }
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from sys_user where tenant_id = ? and user_id = ? and del_flag = '0'",
            Integer.class, tenantId, userId);
        if (count == null || count == 0) {
            throw new ServiceException(message, 400);
        }
    }

    private boolean selfReviewAllowed() {
        try {
            String value = sysConfigService.selectConfigByKey(FocusConstants.CONFIG_REVIEW_SELF_ALLOW);
            if (StrUtil.isBlank(value)) {
                return true;
            }
            return !"false".equalsIgnoreCase(value.trim());
        } catch (Exception e) {
            log.warn("读取参数 {} 失败，默认允许自审", FocusConstants.CONFIG_REVIEW_SELF_ALLOW, e);
            return true;
        }
    }

    private TableDataInfo<FocusAssessmentVo> emptyPage(PageQuery pq) {
        Page<FocusAssessmentVo> empty = new Page<>(pq.getPageNum(), pq.getPageSize(), 0);
        return TableDataInfo.build(empty);
    }

    private List<FocusAssessmentVo> convertList(String tenantId, List<FocusAssessment> records) {
        if (CollUtil.isEmpty(records)) {
            return new ArrayList<>();
        }
        Set<Long> childIds = records.stream().map(FocusAssessment::getChildId)
            .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> userIds = new LinkedHashSet<>();
        for (FocusAssessment a : records) {
            if (a.getAssessorId() != null) {
                userIds.add(a.getAssessorId());
            }
            if (a.getReviewerId() != null) {
                userIds.add(a.getReviewerId());
            }
        }
        Map<Long, ChildInfo> children = childMap(tenantId, childIds);
        Map<Long, String> users = userNames(tenantId, userIds);
        Map<Long, FocusThresholdVersion> thresholds = thresholdMap(records.stream()
            .map(FocusAssessment::getThresholdVersionId).filter(Objects::nonNull).collect(Collectors.toSet()));
        List<FocusAssessmentVo> result = new ArrayList<>();
        for (FocusAssessment a : records) {
            FocusAssessmentVo vo = BeanUtil.copyProperties(a, FocusAssessmentVo.class);
            ChildInfo child = children.get(a.getChildId());
            if (child != null) {
                vo.setChildNo(child.childNo());
                vo.setChildName(child.name());
            }
            vo.setAssessorName(users.get(a.getAssessorId()));
            vo.setReviewerName(users.get(a.getReviewerId()));
            fillThresholdReader(vo, thresholds.get(a.getThresholdVersionId()));
            result.add(vo);
        }
        return result;
    }

    private void fillUserNames(String tenantId, FocusAssessmentVo vo) {
        Set<Long> ids = new LinkedHashSet<>();
        if (vo.getAssessorId() != null) {
            ids.add(vo.getAssessorId());
        }
        if (vo.getReviewerId() != null) {
            ids.add(vo.getReviewerId());
        }
        Map<Long, String> names = userNames(tenantId, ids);
        vo.setAssessorName(names.get(vo.getAssessorId()));
        vo.setReviewerName(names.get(vo.getReviewerId()));
    }

    private void fillThresholdReader(FocusAssessmentVo vo, FocusThresholdVersion threshold) {
        if (threshold == null) {
            vo.setThresholdCalibrated("0");
            return;
        }
        vo.setThresholdVersionCode(threshold.getVersionCode());
        vo.setThresholdVersionName(threshold.getVersionName());
        vo.setThresholdCalibrated(threshold.getCalibrated());
    }

    private Map<Long, ChildInfo> childMap(String tenantId, Collection<Long> ids) {
        Map<Long, ChildInfo> map = new HashMap<>();
        if (CollUtil.isEmpty(ids)) {
            return map;
        }
        String in = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.addAll(ids);
        jdbcTemplate.query("select id, child_no, name, gender, birth_date from focus_child "
                + "where tenant_id = ? and id in (" + in + ")",
            rs -> {
                ChildInfo info = new ChildInfo(rs.getLong("id"), rs.getString("child_no"), rs.getString("name"),
                    rs.getString("gender"),
                    rs.getDate("birth_date") == null ? null : rs.getDate("birth_date").toLocalDate().toString());
                map.put(info.id(), info);
            }, args.toArray());
        return map;
    }

    private Map<Long, FocusThresholdVersion> thresholdMap(Collection<Long> ids) {
        Map<Long, FocusThresholdVersion> map = new HashMap<>();
        if (CollUtil.isEmpty(ids)) {
            return map;
        }
        for (FocusThresholdVersion v : thresholdVersionMapper.selectBatchIds(ids)) {
            map.put(v.getId(), v);
        }
        return map;
    }

    private Map<Long, String> userNames(String tenantId, Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (CollUtil.isEmpty(ids)) {
            return map;
        }
        String in = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.addAll(ids);
        jdbcTemplate.query("select user_id, user_name, nick_name from sys_user "
                + "where tenant_id = ? and user_id in (" + in + ")",
            rs -> {
                String nick = rs.getString("nick_name");
                String userName = rs.getString("user_name");
                map.put(rs.getLong("user_id"), StrUtil.blankToDefault(nick, userName));
            }, args.toArray());
        return map;
    }

    private Map<String, BigDecimal> parseDimScores(String dimScoresJson) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        if (StrUtil.isBlank(dimScoresJson)) {
            return map;
        }
        try {
            JSONObject obj = JSONUtil.parseObj(dimScoresJson);
            for (String key : obj.keySet()) {
                BigDecimal val = obj.getBigDecimal(key);
                if (val != null) {
                    map.put(key, val);
                }
            }
        } catch (Exception e) {
            log.warn("解析评估维度得分失败 assessment dimScoresJson={}", dimScoresJson, e);
        }
        return map;
    }

    private FocusAssessmentItemVo toItemVo(FocusAssessmentItem item, Map<Long, FocusAssessTaskVo> tasks,
                                           Map<Long, String> recorderNames) {
        FocusAssessmentItemVo vo = BeanUtil.copyProperties(item, FocusAssessmentItemVo.class);
        FocusAssessTaskVo task = tasks == null ? null : tasks.get(item.getTaskId());
        if (task != null) {
            vo.setTaskCode(task.getTaskCode());
            vo.setTaskName(task.getTaskName());
        }
        vo.setRecorderName(recorderNames == null ? null : recorderNames.get(item.getRecorderId()));
        return vo;
    }

    private FocusAssessTaskVo toTaskVo(FocusAssessTask task) {
        FocusAssessTaskVo vo = BeanUtil.copyProperties(task, FocusAssessTaskVo.class);
        vo.setReferenced(Boolean.TRUE);
        return vo;
    }

    private Map<String, Object> assessmentSnapshot(FocusAssessment a, String childName) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("assessmentNo", a.getAssessmentNo());
        m.put("childId", a.getChildId());
        if (childName != null) {
            m.put("childName", childName);
        }
        m.put("assessType", a.getAssessType());
        m.put("assessDate", a.getAssessDate() == null ? null : a.getAssessDate().toString());
        m.put("assessorId", a.getAssessorId());
        m.put("status", a.getStatus());
        m.put("thresholdVersionId", a.getThresholdVersionId());
        m.put("frameworkVersion", a.getFrameworkVersion());
        m.put("totalScore", a.getTotalScore());
        m.put("reviewerId", a.getReviewerId());
        m.put("reviewComment", a.getReviewComment());
        m.put("dataSource", a.getDataSource());
        return m;
    }

    private Map<String, Object> itemSnapshot(FocusAssessmentItem item, FocusAssessTask task) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", item.getId());
        m.put("assessmentId", item.getAssessmentId());
        m.put("dimensionCode", item.getDimensionCode());
        if (task != null) {
            m.put("taskCode", task.getTaskCode());
            m.put("taskName", task.getTaskName());
        }
        m.put("taskId", item.getTaskId());
        m.put("taskVersion", item.getTaskVersion());
        m.put("itemKey", item.getItemKey());
        m.put("itemName", item.getItemName());
        m.put("resultLevel", item.getResultLevel());
        m.put("promptLevel", item.getPromptLevel());
        m.put("reactionMs", item.getReactionMs());
        m.put("rounds", item.getRounds());
        m.put("score", item.getScore());
        m.put("dataSource", item.getDataSource());
        return m;
    }

    private String objectName(String assessmentNo, String childName) {
        return StrUtil.subPre(StrUtil.blankToDefault(assessmentNo, "") + " "
            + StrUtil.blankToDefault(childName, ""), 100).trim();
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return t;
    }

    private static String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private record ChildInfo(Long id, String childNo, String name, String gender, String birthDate) {
    }
}
