package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusAssessTask;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusThresholdVersion;
import org.dromara.focus.domain.bo.FocusAssessTaskBo;
import org.dromara.focus.domain.bo.FocusDimensionBo;
import org.dromara.focus.domain.bo.FocusThresholdVersionBo;
import org.dromara.focus.domain.vo.FocusAssessTaskVo;
import org.dromara.focus.domain.vo.FocusDimensionVo;
import org.dromara.focus.domain.vo.FocusThresholdVersionVo;
import org.dromara.focus.mapper.FocusAssessTaskMapper;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusThresholdVersionMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusConfigService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 评估配置中心服务实现（维度 / 评估任务 / 阈值版本，F12.1 / F12.2 / T10）
 *
 * <p>所有查询与更新显式带 {@code tenant_id}，并由 MyBatis-Plus 多租户拦截器兜底；
 * 评估明细 {@code focus_assessment_item.task_id} 引用任务后，原任务行只读，只能以同
 * {@code task_code} + 新 {@code version} 新建版本。</p>
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class FocusConfigServiceImpl implements IFocusConfigService {

    private static final String STATUS_NORMAL = "0";
    private static final String STATUS_DISABLED = "1";
    private static final String CALIBRATED_NO = "0";
    private static final String CALIBRATED_YES = "1";
    private static final Set<String> RESULT_OPTION_VALUES = Set.of("1", "2", "3", "4");
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final Pattern VERSION_PATTERN = Pattern.compile("^[A-Za-z0-9._-]+$");
    private static final BigDecimal MAX_WEIGHT = new BigDecimal("100");
    private static final int AUDIT_JSON_MAX = 2000;

    private final FocusDimensionMapper dimensionMapper;
    private final FocusAssessTaskMapper assessTaskMapper;
    private final FocusThresholdVersionMapper thresholdVersionMapper;
    private final JdbcTemplate jdbcTemplate;
    private final AuditRecorder auditRecorder;

    // ==================== 维度与任务配置树 ====================

    @Override
    public List<FocusDimensionVo> queryDimensionList(String keyword, String status) {
        String tenantId = tenantId();
        String kw = StrUtil.trimToNull(keyword);
        String st = StrUtil.trimToNull(status);
        if (st != null && !STATUS_NORMAL.equals(st) && !STATUS_DISABLED.equals(st)) {
            throw new ServiceException("维度状态不合法（0正常 / 1停用）", 400);
        }
        List<FocusDimension> dimensions = dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .eq(st != null, FocusDimension::getStatus, st)
            .orderByAsc(FocusDimension::getSortOrder)
            .orderByAsc(FocusDimension::getId));
        if (CollUtil.isEmpty(dimensions)) {
            return new ArrayList<>();
        }
        List<FocusAssessTask> tasks = assessTaskMapper.selectList(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getTenantId, tenantId)
            .orderByAsc(FocusAssessTask::getSortOrder)
            .orderByAsc(FocusAssessTask::getId));
        Map<String, List<FocusAssessTask>> byDimension = tasks.stream()
            .collect(Collectors.groupingBy(FocusAssessTask::getDimensionCode));
        Set<Long> referencedIds = referencedTaskIds(tenantId);

        List<FocusDimensionVo> result = new ArrayList<>();
        for (FocusDimension dimension : dimensions) {
            List<FocusAssessTask> dimensionTasks = byDimension.getOrDefault(dimension.getDimensionCode(), List.of());
            if (kw != null && !matchesKeyword(dimension, dimensionTasks, kw)) {
                continue;
            }
            FocusDimensionVo vo = BeanUtil.copyProperties(dimension, FocusDimensionVo.class);
            List<FocusAssessTaskVo> taskVos = dimensionTasks.stream()
                .map(task -> toTaskVo(task, referencedIds.contains(task.getId())))
                .collect(Collectors.toList());
            vo.setTasks(taskVos);
            vo.setTaskCount(taskVos.size());
            result.add(vo);
        }
        return result;
    }

    // ==================== 维度维护 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addDimension(FocusDimensionBo bo) {
        String tenantId = tenantId();
        String code = requireCode(StrUtil.trim(bo.getDimensionCode()), "维度编码", 20, CODE_PATTERN);
        String name = requireText(bo.getDimensionName(), "维度名称", 50);
        String status = normalizeStatus(bo.getStatus(), STATUS_NORMAL);
        String description = StrUtil.trimToNull(bo.getDescription());
        if (description != null && description.length() > 500) {
            throw new ServiceException("维度说明不能超过 500 字", 400);
        }
        Long exists = dimensionMapper.selectCount(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .eq(FocusDimension::getDimensionCode, code));
        if (exists != null && exists > 0) {
            throw new ServiceException("维度编码已存在：" + code, 400);
        }
        Integer sortOrder = bo.getSortOrder() == null ? nextDimensionSort(tenantId) : bo.getSortOrder();

        FocusDimension entity = new FocusDimension();
        entity.setTenantId(tenantId);
        entity.setDimensionCode(code);
        entity.setDimensionName(name);
        entity.setSortOrder(sortOrder);
        entity.setDescription(description);
        entity.setStatus(status);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        dimensionMapper.insert(entity);

        Map<String, Object> after = dimensionSnapshot(entity);
        auditRecorder.record(tenantId, "config", "add", "dimension", String.valueOf(entity.getId()),
            StrUtil.subPre(name, 100), null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editDimension(FocusDimensionBo bo) {
        String tenantId = tenantId();
        if (bo.getId() == null) {
            throw new ServiceException("维度ID不能为空", 400);
        }
        FocusDimension existing = dimensionMapper.selectOne(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getId, bo.getId())
            .eq(FocusDimension::getTenantId, tenantId));
        if (existing == null) {
            throw new ServiceException("维度不存在", 404);
        }
        String requestedCode = StrUtil.trimToNull(bo.getDimensionCode());
        if (requestedCode != null && !Objects.equals(requestedCode, existing.getDimensionCode())) {
            throw new ServiceException("维度编码创建后不可修改", 400);
        }
        String name = requireText(bo.getDimensionName(), "维度名称", 50);
        String status = normalizeStatus(bo.getStatus(), existing.getStatus() == null ? STATUS_NORMAL : existing.getStatus());
        String description = StrUtil.trimToNull(bo.getDescription());
        if (description != null && description.length() > 500) {
            throw new ServiceException("维度说明不能超过 500 字", 400);
        }
        Integer sortOrder = bo.getSortOrder() == null ? existing.getSortOrder() : bo.getSortOrder();

        Map<String, Object> before = dimensionSnapshot(existing);
        dimensionMapper.update(new FocusDimension(), Wrappers.<FocusDimension>lambdaUpdate()
            .eq(FocusDimension::getId, existing.getId())
            .eq(FocusDimension::getTenantId, tenantId)
            .set(FocusDimension::getDimensionName, name)
            .set(FocusDimension::getDescription, description)
            .set(FocusDimension::getSortOrder, sortOrder)
            .set(FocusDimension::getStatus, status)
            .set(FocusDimension::getUpdateTime, new Date()));

        existing.setDimensionName(name);
        existing.setDescription(description);
        existing.setSortOrder(sortOrder);
        existing.setStatus(status);
        Map<String, Object> after = dimensionSnapshot(existing);
        auditRecorder.record(tenantId, "config", "edit", "dimension", String.valueOf(existing.getId()),
            StrUtil.subPre(name, 100), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 评估任务维护 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addTask(FocusAssessTaskBo bo) {
        String tenantId = tenantId();
        NormalizedTask n = normalizeTask(bo, STATUS_NORMAL);
        FocusDimension dimension = requireDimension(tenantId, n.dimensionCode);
        if (STATUS_DISABLED.equals(dimension.getStatus())) {
            throw new ServiceException("所属维度已停用，不可新增任务", 400);
        }
        Long exists = assessTaskMapper.selectCount(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getTenantId, tenantId)
            .eq(FocusAssessTask::getTaskCode, n.taskCode)
            .eq(FocusAssessTask::getVersion, n.version));
        if (exists != null && exists > 0) {
            throw new ServiceException("任务编码与版本已存在：" + n.taskCode + " v" + n.version, 400);
        }
        Integer sortOrder = bo.getSortOrder() == null ? nextTaskSort(tenantId, n.dimensionCode) : bo.getSortOrder();

        FocusAssessTask entity = new FocusAssessTask();
        entity.setTenantId(tenantId);
        entity.setDimensionCode(n.dimensionCode);
        entity.setTaskCode(n.taskCode);
        entity.setTaskName(n.taskName);
        entity.setVersion(n.version);
        entity.setGuideText(n.guideText);
        entity.setResultOptions(n.resultOptions);
        entity.setScoreRule(n.scoreRule);
        entity.setWeight(n.weight);
        entity.setLevelCode(n.levelCode);
        entity.setStatus(n.status);
        entity.setSortOrder(sortOrder);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        assessTaskMapper.insert(entity);

        Map<String, Object> after = taskSnapshot(entity);
        auditRecorder.record(tenantId, "config", "add", "assess_task", String.valueOf(entity.getId()),
            taskObjectName(entity), null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editTask(FocusAssessTaskBo bo) {
        String tenantId = tenantId();
        if (bo.getId() == null) {
            throw new ServiceException("任务ID不能为空", 400);
        }
        FocusAssessTask existing = assessTaskMapper.selectOne(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getId, bo.getId())
            .eq(FocusAssessTask::getTenantId, tenantId));
        if (existing == null) {
            throw new ServiceException("评估任务不存在", 404);
        }
        if (isTaskReferenced(tenantId, existing.getId())) {
            throw new ServiceException("该任务已被评估引用，不可修改，请新建版本", 40904);
        }
        NormalizedTask n = normalizeTask(bo, existing.getStatus() == null ? STATUS_NORMAL : existing.getStatus());
        if (!Objects.equals(existing.getTaskCode(), n.taskCode) || !Objects.equals(existing.getVersion(), n.version)) {
            throw new ServiceException("任务编码与版本创建后不可修改，如需调整请新建版本", 400);
        }
        if (!Objects.equals(existing.getDimensionCode(), n.dimensionCode)) {
            FocusDimension target = requireDimension(tenantId, n.dimensionCode);
            if (STATUS_DISABLED.equals(target.getStatus())) {
                throw new ServiceException("目标维度已停用，不可调整归属", 400);
            }
        }
        Integer sortOrder = bo.getSortOrder() == null ? existing.getSortOrder() : bo.getSortOrder();

        Map<String, Object> before = taskSnapshot(existing);
        assessTaskMapper.update(new FocusAssessTask(), Wrappers.<FocusAssessTask>lambdaUpdate()
            .eq(FocusAssessTask::getId, existing.getId())
            .eq(FocusAssessTask::getTenantId, tenantId)
            .set(FocusAssessTask::getDimensionCode, n.dimensionCode)
            .set(FocusAssessTask::getTaskName, n.taskName)
            .set(FocusAssessTask::getGuideText, n.guideText)
            .set(FocusAssessTask::getResultOptions, n.resultOptions)
            .set(FocusAssessTask::getScoreRule, n.scoreRule)
            .set(FocusAssessTask::getWeight, n.weight)
            .set(FocusAssessTask::getLevelCode, n.levelCode)
            .set(FocusAssessTask::getStatus, n.status)
            .set(FocusAssessTask::getSortOrder, sortOrder)
            .set(FocusAssessTask::getUpdateTime, new Date()));

        existing.setDimensionCode(n.dimensionCode);
        existing.setTaskName(n.taskName);
        existing.setGuideText(n.guideText);
        existing.setResultOptions(n.resultOptions);
        existing.setScoreRule(n.scoreRule);
        existing.setWeight(n.weight);
        existing.setLevelCode(n.levelCode);
        existing.setStatus(n.status);
        existing.setSortOrder(sortOrder);
        Map<String, Object> after = taskSnapshot(existing);
        auditRecorder.record(tenantId, "config", "edit", "assess_task", String.valueOf(existing.getId()),
            taskObjectName(existing), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 阈值版本 ====================

    @Override
    public List<FocusThresholdVersionVo> queryThresholdList() {
        String tenantId = tenantId();
        return thresholdVersionMapper.selectList(Wrappers.<FocusThresholdVersion>lambdaQuery()
                .eq(FocusThresholdVersion::getTenantId, tenantId)
                .orderByDesc(FocusThresholdVersion::getCreateTime)
                .orderByDesc(FocusThresholdVersion::getId))
            .stream()
            .map(v -> BeanUtil.copyProperties(v, FocusThresholdVersionVo.class))
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addThreshold(FocusThresholdVersionBo bo) {
        String tenantId = tenantId();
        String code = requireCode(StrUtil.trim(bo.getVersionCode()), "版本编码", 20, VERSION_PATTERN);
        String name = StrUtil.trimToNull(bo.getVersionName());
        if (name != null && name.length() > 100) {
            throw new ServiceException("版本名称不能超过 100 字", 400);
        }
        String status = normalizeStatus(bo.getStatus(), STATUS_NORMAL);
        String rulesJson = normalizeRulesJson(bo.getRulesJson());
        Long exists = thresholdVersionMapper.selectCount(Wrappers.<FocusThresholdVersion>lambdaQuery()
            .eq(FocusThresholdVersion::getTenantId, tenantId)
            .eq(FocusThresholdVersion::getVersionCode, code));
        if (exists != null && exists > 0) {
            throw new ServiceException("阈值版本编码已存在：" + code, 400);
        }

        FocusThresholdVersion entity = new FocusThresholdVersion();
        entity.setTenantId(tenantId);
        entity.setVersionCode(code);
        entity.setVersionName(name);
        entity.setCalibrated(CALIBRATED_NO);
        entity.setRulesJson(rulesJson);
        entity.setStatus(status);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        thresholdVersionMapper.insert(entity);

        Map<String, Object> after = thresholdSnapshot(entity);
        auditRecorder.record(tenantId, "config", "add", "threshold_version", String.valueOf(entity.getId()),
            thresholdObjectName(entity), null, truncateJson(JSONUtil.toJsonStr(after)), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void calibrateThreshold(Long id) {
        String tenantId = tenantId();
        if (id == null) {
            throw new ServiceException("阈值版本ID不能为空", 400);
        }
        FocusThresholdVersion existing = thresholdVersionMapper.selectOne(Wrappers.<FocusThresholdVersion>lambdaQuery()
            .eq(FocusThresholdVersion::getId, id)
            .eq(FocusThresholdVersion::getTenantId, tenantId));
        if (existing == null) {
            throw new ServiceException("阈值版本不存在", 404);
        }
        if (CALIBRATED_YES.equals(existing.getCalibrated())) {
            return;
        }
        Map<String, Object> before = thresholdSnapshot(existing);
        String updatedRules = markRulesCalibrated(existing.getRulesJson());
        thresholdVersionMapper.update(new FocusThresholdVersion(), Wrappers.<FocusThresholdVersion>lambdaUpdate()
            .eq(FocusThresholdVersion::getId, existing.getId())
            .eq(FocusThresholdVersion::getTenantId, tenantId)
            .set(FocusThresholdVersion::getCalibrated, CALIBRATED_YES)
            .set(FocusThresholdVersion::getRulesJson, updatedRules)
            .set(FocusThresholdVersion::getUpdateTime, new Date()));
        existing.setCalibrated(CALIBRATED_YES);
        existing.setRulesJson(updatedRules);
        Map<String, Object> after = thresholdSnapshot(existing);
        auditRecorder.record(tenantId, "config", "calibrate", "threshold_version", String.valueOf(existing.getId()),
            thresholdObjectName(existing), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    // ==================== 内部工具 ====================

    private Set<Long> referencedTaskIds(String tenantId) {
        List<Long> ids = jdbcTemplate.queryForList(
            "select distinct task_id from focus_assessment_item where tenant_id = ? and task_id is not null",
            Long.class, tenantId);
        return new HashSet<>(ids);
    }

    private boolean isTaskReferenced(String tenantId, Long taskId) {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from focus_assessment_item where tenant_id = ? and task_id = ?",
            Integer.class, tenantId, taskId);
        return count != null && count > 0;
    }

    private FocusDimension requireDimension(String tenantId, String dimensionCode) {
        FocusDimension dimension = dimensionMapper.selectOne(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .eq(FocusDimension::getDimensionCode, dimensionCode));
        if (dimension == null) {
            throw new ServiceException("所属维度不存在：" + dimensionCode, 404);
        }
        return dimension;
    }

    private NormalizedTask normalizeTask(FocusAssessTaskBo bo, String defaultStatus) {
        NormalizedTask n = new NormalizedTask();
        n.dimensionCode = requireText(bo.getDimensionCode(), "所属维度", 20);
        n.taskCode = requireCode(StrUtil.trim(bo.getTaskCode()), "任务编码", 50, CODE_PATTERN);
        n.taskName = requireText(bo.getTaskName(), "任务名称", 100);
        n.version = requireCode(StrUtil.trim(bo.getVersion()), "版本", 20, VERSION_PATTERN);
        n.guideText = trimSize(bo.getGuideText(), "指导语", 500);
        n.resultOptions = normalizeResultOptions(bo.getResultOptions());
        n.scoreRule = trimSize(bo.getScoreRule(), "计分规则编码", 50);
        n.levelCode = trimSize(bo.getLevelCode(), "适用难度级别", 30);
        if (bo.getWeight() != null
            && (bo.getWeight().compareTo(BigDecimal.ZERO) < 0 || bo.getWeight().compareTo(MAX_WEIGHT) > 0)) {
            throw new ServiceException("权重须在 0–100 之间", 400);
        }
        n.weight = bo.getWeight();
        n.status = normalizeStatus(bo.getStatus(), defaultStatus);
        return n;
    }

    private String normalizeResultOptions(String raw) {
        String text = StrUtil.trimToNull(raw);
        if (text == null) {
            return null;
        }
        if (text.length() > 200) {
            throw new ServiceException("表现项选项不能超过 200 字", 400);
        }
        LinkedHashSet<String> tokens = new LinkedHashSet<>();
        for (String part : text.split(",")) {
            String token = part.trim();
            if (token.isEmpty()) {
                throw new ServiceException("表现项选项格式不合法（逗号分隔，取值 1,2,3,4）", 400);
            }
            if (!RESULT_OPTION_VALUES.contains(token)) {
                throw new ServiceException("表现项选项不合法：" + token + "（仅支持 1独立完成 2提示下完成 3未能完成 4未评估）", 400);
            }
            if (!tokens.add(token)) {
                throw new ServiceException("表现项选项重复：" + token, 400);
            }
        }
        return String.join(",", tokens);
    }

    private String normalizeRulesJson(String raw) {
        String text = StrUtil.trim(boOrBlank(raw));
        if (text.isEmpty()) {
            throw new ServiceException("阈值规则不能为空", 400);
        }
        if (text.length() > 10000) {
            throw new ServiceException("阈值规则不能超过 10000 字", 400);
        }
        Object parsed;
        try {
            parsed = JSONUtil.parse(text);
        } catch (Exception e) {
            throw new ServiceException("阈值规则须为合法 JSON 对象，如 {\"bands\":[],\"weights\":{}}", 400);
        }
        if (!(parsed instanceof JSONObject obj)) {
            throw new ServiceException("阈值规则须为 JSON 对象（不能是数组或标量）", 400);
        }
        obj.set("calibrated", false);
        return obj.toString();
    }

    private String markRulesCalibrated(String rulesJson) {
        if (StrUtil.isBlank(rulesJson)) {
            return rulesJson;
        }
        try {
            Object parsed = JSONUtil.parse(rulesJson);
            if (parsed instanceof JSONObject obj) {
                obj.set("calibrated", true);
                return obj.toString();
            }
        } catch (Exception ignored) {
            // 历史数据非合法 JSON 时仅更新 calibrated 列，不阻断校准
        }
        return rulesJson;
    }

    private String requireCode(String value, String label, int maxLen, Pattern pattern) {
        if (StrUtil.isBlank(value)) {
            throw new ServiceException(label + "不能为空", 400);
        }
        if (value.length() > maxLen) {
            throw new ServiceException(label + "不能超过 " + maxLen + " 字", 400);
        }
        if (!pattern.matcher(value).matches()) {
            throw new ServiceException(label + "格式不合法", 400);
        }
        return value;
    }

    private String requireText(String value, String label, int maxLen) {
        String text = StrUtil.trimToNull(value);
        if (text == null) {
            throw new ServiceException(label + "不能为空", 400);
        }
        if (text.length() > maxLen) {
            throw new ServiceException(label + "不能超过 " + maxLen + " 字", 400);
        }
        return text;
    }

    private String trimSize(String value, String label, int maxLen) {
        String text = StrUtil.trimToNull(value);
        if (text != null && text.length() > maxLen) {
            throw new ServiceException(label + "不能超过 " + maxLen + " 字", 400);
        }
        return text;
    }

    private String normalizeStatus(String raw, String defaultStatus) {
        String status = StrUtil.isBlank(raw) ? defaultStatus : StrUtil.trim(raw);
        if (!STATUS_NORMAL.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw new ServiceException("状态不合法（0正常 / 1停用）", 400);
        }
        return status;
    }

    private Integer nextDimensionSort(String tenantId) {
        List<Integer> sorts = dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
                .select(FocusDimension::getSortOrder)
                .eq(FocusDimension::getTenantId, tenantId))
            .stream().map(FocusDimension::getSortOrder).filter(Objects::nonNull).sorted().collect(Collectors.toList());
        return sorts.isEmpty() ? 1 : sorts.get(sorts.size() - 1) + 1;
    }

    private Integer nextTaskSort(String tenantId, String dimensionCode) {
        List<Integer> sorts = assessTaskMapper.selectList(Wrappers.<FocusAssessTask>lambdaQuery()
                .select(FocusAssessTask::getSortOrder)
                .eq(FocusAssessTask::getTenantId, tenantId)
                .eq(FocusAssessTask::getDimensionCode, dimensionCode))
            .stream().map(FocusAssessTask::getSortOrder).filter(Objects::nonNull).sorted().collect(Collectors.toList());
        return sorts.isEmpty() ? 1 : sorts.get(sorts.size() - 1) + 1;
    }

    private boolean matchesKeyword(FocusDimension dimension, List<FocusAssessTask> tasks, String kw) {
        String lower = kw.toLowerCase();
        if (containsIgnoreCase(dimension.getDimensionCode(), lower)
            || containsIgnoreCase(dimension.getDimensionName(), lower)) {
            return true;
        }
        return tasks.stream().anyMatch(t -> containsIgnoreCase(t.getTaskCode(), lower)
            || containsIgnoreCase(t.getTaskName(), lower));
    }

    private static boolean containsIgnoreCase(String value, String lowerKeyword) {
        return value != null && value.toLowerCase().contains(lowerKeyword);
    }

    private FocusAssessTaskVo toTaskVo(FocusAssessTask task, boolean referenced) {
        FocusAssessTaskVo vo = BeanUtil.copyProperties(task, FocusAssessTaskVo.class);
        vo.setReferenced(referenced);
        return vo;
    }

    private Map<String, Object> dimensionSnapshot(FocusDimension d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("dimensionCode", d.getDimensionCode());
        m.put("dimensionName", d.getDimensionName());
        m.put("sortOrder", d.getSortOrder());
        m.put("description", d.getDescription());
        m.put("status", d.getStatus());
        return m;
    }

    private Map<String, Object> taskSnapshot(FocusAssessTask t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("dimensionCode", t.getDimensionCode());
        m.put("taskCode", t.getTaskCode());
        m.put("taskName", t.getTaskName());
        m.put("version", t.getVersion());
        m.put("guideText", t.getGuideText());
        m.put("resultOptions", t.getResultOptions());
        m.put("scoreRule", t.getScoreRule());
        m.put("weight", t.getWeight());
        m.put("levelCode", t.getLevelCode());
        m.put("status", t.getStatus());
        m.put("sortOrder", t.getSortOrder());
        return m;
    }

    private Map<String, Object> thresholdSnapshot(FocusThresholdVersion v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", v.getId());
        m.put("versionCode", v.getVersionCode());
        m.put("versionName", v.getVersionName());
        m.put("calibrated", v.getCalibrated());
        m.put("status", v.getStatus());
        m.put("rulesJson", v.getRulesJson());
        return m;
    }

    private String taskObjectName(FocusAssessTask t) {
        return StrUtil.subPre(t.getTaskCode() + " v" + t.getVersion() + " " + t.getTaskName(), 100);
    }

    private String thresholdObjectName(FocusThresholdVersion v) {
        String name = v.getVersionName() == null ? "" : " " + v.getVersionName();
        return StrUtil.subPre(v.getVersionCode() + name, 100);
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

    private static String boOrBlank(String s) {
        return s == null ? "" : s;
    }

    private static final class NormalizedTask {
        private String dimensionCode;
        private String guideText;
        private String levelCode;
        private String resultOptions;
        private String scoreRule;
        private String status;
        private String taskCode;
        private String taskName;
        private String version;
        private BigDecimal weight;
    }
}