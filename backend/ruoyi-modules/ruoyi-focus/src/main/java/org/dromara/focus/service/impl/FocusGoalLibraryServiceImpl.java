package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusGoalLibrary;
import org.dromara.focus.domain.bo.FocusGoalLibraryBo;
import org.dromara.focus.domain.service.GoalQuantifyValidator;
import org.dromara.focus.domain.vo.FocusGoalLibraryVo;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusGoalLibraryMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusGoalLibraryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 目标库配置服务实现（F4.4 / F12.3 / T16）。
 *
 * <p>目标库是计划目标的参考模板，只做配置维护；目标描述 / 提示 / 频次复用
 * {@link GoalQuantifyValidator} 做医疗化禁用词校验（40022）。删除为逻辑删除（del_flag=1），
 * 已删除记录不参与列表与筛选。</p>
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class FocusGoalLibraryServiceImpl implements IFocusGoalLibraryService {

    private static final String STATUS_NORMAL = "0";
    private static final String STATUS_DISABLED = "1";
    private static final Set<String> DIFFICULTIES = Set.of("1", "2", "3");
    private static final Set<String> MEASURE_METHODS = Set.of("1", "2", "3", "4");
    private static final int AUDIT_JSON_MAX = 2000;

    private final FocusGoalLibraryMapper goalLibraryMapper;
    private final FocusDimensionMapper dimensionMapper;
    private final GoalQuantifyValidator goalQuantifyValidator;
    private final AuditRecorder auditRecorder;

    @Override
    public List<FocusGoalLibraryVo> queryGoalLibrary(String keyword, String dimensionCode, String ageRange,
                                                     String difficulty, String status) {
        String tenantId = tenantId();
        String kw = StrUtil.trimToNull(keyword);
        String dim = StrUtil.trimToNull(dimensionCode);
        String age = StrUtil.trimToNull(ageRange);
        String diff = StrUtil.trimToNull(difficulty);
        String st = StrUtil.trimToNull(status);
        if (diff != null && !DIFFICULTIES.contains(diff)) {
            throw new ServiceException("难度只能为 1 L1 / 2 L2 / 3 L3", 400);
        }
        if (st != null && !STATUS_NORMAL.equals(st) && !STATUS_DISABLED.equals(st)) {
            throw new ServiceException("状态不合法（0正常 / 1停用）", 400);
        }
        List<FocusGoalLibrary> list = goalLibraryMapper.selectList(Wrappers.<FocusGoalLibrary>lambdaQuery()
            .eq(FocusGoalLibrary::getTenantId, tenantId)
            .eq(dim != null, FocusGoalLibrary::getDimensionCode, dim)
            .eq(age != null, FocusGoalLibrary::getAgeRange, age)
            .eq(diff != null, FocusGoalLibrary::getDifficulty, diff)
            .eq(st != null, FocusGoalLibrary::getStatus, st)
            .and(kw != null, w -> w.like(FocusGoalLibrary::getGoalDesc, kw)
                .or().like(FocusGoalLibrary::getBaselineHint, kw)
                .or().like(FocusGoalLibrary::getTargetHint, kw)
                .or().like(FocusGoalLibrary::getDimensionCode, kw))
            .orderByAsc(FocusGoalLibrary::getSortOrder)
            .orderByAsc(FocusGoalLibrary::getId));

        Map<String, String> dimNames = dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
                .eq(FocusDimension::getTenantId, tenantId))
            .stream()
            .collect(Collectors.toMap(FocusDimension::getDimensionCode, FocusDimension::getDimensionName,
                (a, b) -> a));

        List<FocusGoalLibraryVo> result = new ArrayList<>();
        for (FocusGoalLibrary item : list) {
            FocusGoalLibraryVo vo = BeanUtil.copyProperties(item, FocusGoalLibraryVo.class);
            vo.setDimensionName(dimNames.get(item.getDimensionCode()));
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addGoalLibrary(FocusGoalLibraryBo bo) {
        String tenantId = tenantId();
        NormalizedGoal n = normalize(bo, STATUS_NORMAL);
        FocusDimension dimension = requireDimension(tenantId, n.dimensionCode);
        if (STATUS_DISABLED.equals(dimension.getStatus())) {
            throw new ServiceException("所属维度已停用，不可新增目标", 400);
        }
        ensureGoalDescUnique(tenantId, n.dimensionCode, n.goalDesc, null);
        Integer sortOrder = bo.getSortOrder() == null ? nextSortOrder(tenantId) : bo.getSortOrder();

        FocusGoalLibrary entity = new FocusGoalLibrary();
        entity.setTenantId(tenantId);
        entity.setDimensionCode(n.dimensionCode);
        entity.setAgeRange(n.ageRange);
        entity.setDifficulty(n.difficulty);
        entity.setGoalDesc(n.goalDesc);
        entity.setBaselineHint(n.baselineHint);
        entity.setTargetHint(n.targetHint);
        entity.setMeasureMethod(n.measureMethod);
        entity.setMeasureFreq(n.measureFreq);
        entity.setStatus(n.status);
        entity.setSortOrder(sortOrder);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        goalLibraryMapper.insert(entity);

        auditRecorder.record(tenantId, "config", "add", "goal_library", String.valueOf(entity.getId()),
            StrUtil.subPre(n.goalDesc, 100), null, snapshotJson(entity), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editGoalLibrary(FocusGoalLibraryBo bo) {
        String tenantId = tenantId();
        if (bo.getId() == null) {
            throw new ServiceException("目标ID不能为空", 400);
        }
        FocusGoalLibrary existing = goalLibraryMapper.selectOne(Wrappers.<FocusGoalLibrary>lambdaQuery()
            .eq(FocusGoalLibrary::getId, bo.getId())
            .eq(FocusGoalLibrary::getTenantId, tenantId));
        if (existing == null) {
            throw new ServiceException("目标库条目不存在", 404);
        }
        NormalizedGoal n = normalize(bo, existing.getStatus() == null ? STATUS_NORMAL : existing.getStatus());
        FocusDimension dimension = requireDimension(tenantId, n.dimensionCode);
        boolean dimensionChanged = !Objects.equals(existing.getDimensionCode(), n.dimensionCode);
        if (dimensionChanged && STATUS_DISABLED.equals(dimension.getStatus())) {
            throw new ServiceException("所属维度已停用，不可调整到该维度", 400);
        }
        ensureGoalDescUnique(tenantId, n.dimensionCode, n.goalDesc, existing.getId());
        Integer sortOrder = bo.getSortOrder() == null ? existing.getSortOrder() : bo.getSortOrder();
        Map<String, Object> before = snapshot(existing);

        goalLibraryMapper.update(new FocusGoalLibrary(), Wrappers.<FocusGoalLibrary>lambdaUpdate()
            .eq(FocusGoalLibrary::getId, existing.getId())
            .eq(FocusGoalLibrary::getTenantId, tenantId)
            .set(FocusGoalLibrary::getDimensionCode, n.dimensionCode)
            .set(FocusGoalLibrary::getAgeRange, n.ageRange)
            .set(FocusGoalLibrary::getDifficulty, n.difficulty)
            .set(FocusGoalLibrary::getGoalDesc, n.goalDesc)
            .set(FocusGoalLibrary::getBaselineHint, n.baselineHint)
            .set(FocusGoalLibrary::getTargetHint, n.targetHint)
            .set(FocusGoalLibrary::getMeasureMethod, n.measureMethod)
            .set(FocusGoalLibrary::getMeasureFreq, n.measureFreq)
            .set(FocusGoalLibrary::getStatus, n.status)
            .set(FocusGoalLibrary::getSortOrder, sortOrder)
            .set(FocusGoalLibrary::getUpdateTime, new Date()));

        existing.setDimensionCode(n.dimensionCode);
        existing.setAgeRange(n.ageRange);
        existing.setDifficulty(n.difficulty);
        existing.setGoalDesc(n.goalDesc);
        existing.setBaselineHint(n.baselineHint);
        existing.setTargetHint(n.targetHint);
        existing.setMeasureMethod(n.measureMethod);
        existing.setMeasureFreq(n.measureFreq);
        existing.setStatus(n.status);
        existing.setSortOrder(sortOrder);
        auditRecorder.record(tenantId, "config", "edit", "goal_library", String.valueOf(existing.getId()),
            StrUtil.subPre(n.goalDesc, 100), truncateJson(JSONUtil.toJsonStr(before)),
            snapshotJson(existing), "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeGoalLibrary(Long id) {
        String tenantId = tenantId();
        if (id == null) {
            throw new ServiceException("目标ID不能为空", 400);
        }
        FocusGoalLibrary existing = goalLibraryMapper.selectOne(Wrappers.<FocusGoalLibrary>lambdaQuery()
            .eq(FocusGoalLibrary::getId, id)
            .eq(FocusGoalLibrary::getTenantId, tenantId));
        if (existing == null) {
            throw new ServiceException("目标库条目不存在", 404);
        }
        Map<String, Object> before = snapshot(existing);
        goalLibraryMapper.update(new FocusGoalLibrary(), Wrappers.<FocusGoalLibrary>lambdaUpdate()
            .eq(FocusGoalLibrary::getId, id)
            .eq(FocusGoalLibrary::getTenantId, tenantId)
            .eq(FocusGoalLibrary::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusGoalLibrary::getDelFlag, FocusConstants.DEL_FLAG_DELETED)
            .set(FocusGoalLibrary::getUpdateTime, new Date()));
        existing.setDelFlag(FocusConstants.DEL_FLAG_DELETED);
        Map<String, Object> after = snapshot(existing);
        auditRecorder.record(tenantId, "config", "remove", "goal_library", String.valueOf(id),
            StrUtil.subPre(existing.getGoalDesc(), 100), truncateJson(JSONUtil.toJsonStr(before)),
            truncateJson(JSONUtil.toJsonStr(after)), "1", null);
    }

    private NormalizedGoal normalize(FocusGoalLibraryBo bo, String defaultStatus) {
        NormalizedGoal n = new NormalizedGoal();
        if (bo.getDimensionCode() == null || StrUtil.isBlank(bo.getDimensionCode())) {
            throw new ServiceException("所属维度不能为空", 400);
        }
        String dim = StrUtil.trim(bo.getDimensionCode());
        if (dim.length() > 20) {
            throw new ServiceException("维度编码不能超过 20 字", 400);
        }
        n.dimensionCode = dim;
        n.ageRange = requireText(bo.getAgeRange(), "年龄段", 20);
        String difficulty = StrUtil.trimToNull(bo.getDifficulty());
        if (difficulty == null) {
            throw new ServiceException("难度不能为空", 400);
        }
        if (!DIFFICULTIES.contains(difficulty)) {
            throw new ServiceException("难度只能为 1 L1 / 2 L2 / 3 L3", 400);
        }
        n.difficulty = difficulty;
        n.goalDesc = requireText(bo.getGoalDesc(), "目标描述", 500);
        n.baselineHint = trimSize(bo.getBaselineHint(), "基线提示", 200);
        n.targetHint = trimSize(bo.getTargetHint(), "目标提示", 200);
        String method = StrUtil.trimToNull(bo.getMeasureMethod());
        if (method == null) {
            throw new ServiceException("测量方法不能为空", 400);
        }
        if (!MEASURE_METHODS.contains(method)) {
            throw new ServiceException("测量方法只能为 1 观察量表 / 2 次数记录 / 3 测试 / 4 其他", 400);
        }
        n.measureMethod = method;
        n.measureFreq = requireText(bo.getMeasureFreq(), "评量频次", 50);
        goalQuantifyValidator.assertTextClean(n.goalDesc, n.baselineHint, n.targetHint, n.measureFreq);
        n.status = normalizeStatus(bo.getStatus(), defaultStatus);
        return n;
    }

    private FocusDimension requireDimension(String tenantId, String dimensionCode) {
        FocusDimension dimension = dimensionMapper.selectOne(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .eq(FocusDimension::getDimensionCode, dimensionCode));
        if (dimension == null) {
            throw new ServiceException("所属维度不存在：" + dimensionCode, 400);
        }
        return dimension;
    }

    private void ensureGoalDescUnique(String tenantId, String dimensionCode, String goalDesc, Long excludeId) {
        Long count = goalLibraryMapper.selectCount(Wrappers.<FocusGoalLibrary>lambdaQuery()
            .eq(FocusGoalLibrary::getTenantId, tenantId)
            .eq(FocusGoalLibrary::getDimensionCode, dimensionCode)
            .eq(FocusGoalLibrary::getGoalDesc, goalDesc)
            .ne(excludeId != null, FocusGoalLibrary::getId, excludeId));
        if (count != null && count > 0) {
            throw new ServiceException("同维度下目标描述已存在，请调整后再保存", 400);
        }
    }

    private Integer nextSortOrder(String tenantId) {
        List<Integer> sorts = goalLibraryMapper.selectList(Wrappers.<FocusGoalLibrary>lambdaQuery()
                .select(FocusGoalLibrary::getSortOrder)
                .eq(FocusGoalLibrary::getTenantId, tenantId))
            .stream().map(FocusGoalLibrary::getSortOrder).filter(Objects::nonNull)
            .sorted().collect(Collectors.toList());
        return sorts.isEmpty() ? 1 : sorts.get(sorts.size() - 1) + 1;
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

    private Map<String, Object> snapshot(FocusGoalLibrary e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("dimensionCode", e.getDimensionCode());
        m.put("ageRange", e.getAgeRange());
        m.put("difficulty", e.getDifficulty());
        m.put("goalDesc", e.getGoalDesc());
        m.put("baselineHint", e.getBaselineHint());
        m.put("targetHint", e.getTargetHint());
        m.put("measureMethod", e.getMeasureMethod());
        m.put("measureFreq", e.getMeasureFreq());
        m.put("status", e.getStatus());
        m.put("sortOrder", e.getSortOrder());
        m.put("delFlag", e.getDelFlag());
        return m;
    }

    private String snapshotJson(FocusGoalLibrary e) {
        return truncateJson(JSONUtil.toJsonStr(snapshot(e)));
    }

    private static String truncateJson(String json) {
        return json == null ? null : StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return t;
    }

    private static final class NormalizedGoal {
        private String ageRange;
        private String baselineHint;
        private String difficulty;
        private String dimensionCode;
        private String goalDesc;
        private String measureFreq;
        private String measureMethod;
        private String status;
        private String targetHint;
    }
}