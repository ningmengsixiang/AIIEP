package org.dromara.focus.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusLevel;
import org.dromara.focus.domain.bo.FocusLevelBo;
import org.dromara.focus.domain.bo.FocusLevelStatusBo;
import org.dromara.focus.domain.vo.FocusLevelVo;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusLevelMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.IFocusLevelService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 关卡库配置服务实现（F12.3 / T17）。
 *
 * <p>关卡编码租户内唯一；目标维度须为当前租户已配置的维度编码（逗号分隔、去重规范化）；
 * 不提供物理 / 逻辑删除，停用通过上下架状态切换（0 下架 / 1 上架），已下架关卡仍可被历史计划项引用，
 * 但训练计划项新增或切换关卡时只能选择上架关卡。</p>
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Service
public class FocusLevelServiceImpl implements IFocusLevelService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final Pattern ASSET_VERSION_PATTERN = Pattern.compile("^[A-Za-z0-9._-]+$");
    private static final Set<String> DIFFICULTIES = Set.of("1", "2", "3");
    private static final Set<String> GAME_TYPES = Set.of(
        "find_symbol", "memory_grid", "schulte_grid", "sound_match", "go_nogo",
        "2d_touch", "eye", "tablet");
    private static final Set<String> STATUSES = Set.of(FocusConstants.LEVEL_STATUS_OFF, FocusConstants.LEVEL_STATUS_ON);
    private static final int AUDIT_JSON_MAX = 2000;

    private final FocusLevelMapper levelMapper;
    private final FocusDimensionMapper dimensionMapper;
    private final AuditRecorder auditRecorder;

    @Override
    public List<FocusLevelVo> queryLevelList(String keyword, String difficulty, String status, String gameType) {
        String tenantId = tenantId();
        String kw = StrUtil.trimToNull(keyword);
        String diff = StrUtil.trimToNull(difficulty);
        String st = StrUtil.trimToNull(status);
        String gt = StrUtil.trimToNull(gameType);
        if (diff != null && !DIFFICULTIES.contains(diff)) {
            throw new ServiceException("难度只能为 1 L1 / 2 L2 / 3 L3", 400);
        }
        if (st != null && !STATUSES.contains(st)) {
            throw new ServiceException("关卡状态不合法（1上架 / 0下架）", 400);
        }
        if (gt != null && !GAME_TYPES.contains(gt)) {
            throw new ServiceException("训练工具不合法（find_symbol / memory_grid / schulte_grid / sound_match / go_nogo）", 400);
        }
        List<FocusLevel> levels = levelMapper.selectList(Wrappers.<FocusLevel>lambdaQuery()
            .eq(FocusLevel::getTenantId, tenantId)
            .eq(FocusLevel::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .eq(diff != null, FocusLevel::getDifficulty, diff)
            .eq(st != null, FocusLevel::getStatus, st)
            .eq(gt != null, FocusLevel::getGameType, gt)
            .and(kw != null, w -> w.like(FocusLevel::getLevelCode, kw)
                .or().like(FocusLevel::getLevelName, kw)
                .or().like(FocusLevel::getPlayDesc, kw))
            .orderByAsc(FocusLevel::getSortOrder)
            .orderByAsc(FocusLevel::getId));

        Map<String, String> dimensionNames = dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
                .eq(FocusDimension::getTenantId, tenantId))
            .stream()
            .collect(Collectors.toMap(FocusDimension::getDimensionCode, FocusDimension::getDimensionName,
                (a, b) -> a));
        List<FocusLevelVo> result = new ArrayList<>();
        for (FocusLevel level : levels) {
            FocusLevelVo vo = BeanUtil.copyProperties(level, FocusLevelVo.class);
            vo.setDimensionName(dimensionNamesOf(level.getDimensions(), dimensionNames));
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addLevel(FocusLevelBo bo) {
        String tenantId = tenantId();
        NormalizedLevel n = normalize(bo, null);
        ensureCodeUnique(tenantId, n.levelCode, null);
        Integer sortOrder = bo.getSortOrder() == null ? nextSortOrder(tenantId) : bo.getSortOrder();

        FocusLevel entity = new FocusLevel();
        entity.setTenantId(tenantId);
        entity.setLevelCode(n.levelCode);
        entity.setLevelName(n.levelName);
        entity.setDimensions(n.dimensions);
        entity.setDifficulty(n.difficulty);
        entity.setPlayDesc(n.playDesc);
        entity.setDurationSec(n.durationSec);
        entity.setAgeRange(n.ageRange);
        entity.setAssetVersion(n.assetVersion);
        entity.setGameType(n.gameType);
        entity.setStatus(n.status);
        entity.setSortOrder(sortOrder);
        entity.setRemark(n.remark);
        entity.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        levelMapper.insert(entity);

        auditRecorder.record(tenantId, "config", "add", "level", String.valueOf(entity.getId()),
            StrUtil.subPre(n.levelName, 100), null, snapshotJson(entity), "1", null);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editLevel(FocusLevelBo bo) {
        String tenantId = tenantId();
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("关卡ID不能为空", 400);
        }
        FocusLevel existing = requireLevel(tenantId, bo.getId());
        NormalizedLevel n = normalize(bo, existing);
        ensureCodeUnique(tenantId, n.levelCode, existing.getId());
        Integer sortOrder = bo.getSortOrder() == null ? existing.getSortOrder() : bo.getSortOrder();
        String beforeJson = snapshotJson(existing);

        levelMapper.update(new FocusLevel(), Wrappers.<FocusLevel>lambdaUpdate()
            .eq(FocusLevel::getId, existing.getId())
            .eq(FocusLevel::getTenantId, tenantId)
            .eq(FocusLevel::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusLevel::getLevelCode, n.levelCode)
            .set(FocusLevel::getLevelName, n.levelName)
            .set(FocusLevel::getDimensions, n.dimensions)
            .set(FocusLevel::getDifficulty, n.difficulty)
            .set(FocusLevel::getPlayDesc, n.playDesc)
            .set(FocusLevel::getDurationSec, n.durationSec)
            .set(FocusLevel::getAgeRange, n.ageRange)
            .set(FocusLevel::getAssetVersion, n.assetVersion)
            .set(FocusLevel::getGameType, n.gameType)
            .set(FocusLevel::getStatus, n.status)
            .set(FocusLevel::getSortOrder, sortOrder)
            .set(FocusLevel::getRemark, n.remark)
            .set(FocusLevel::getUpdateTime, new Date()));

        existing.setLevelCode(n.levelCode);
        existing.setLevelName(n.levelName);
        existing.setDimensions(n.dimensions);
        existing.setDifficulty(n.difficulty);
        existing.setPlayDesc(n.playDesc);
        existing.setDurationSec(n.durationSec);
        existing.setAgeRange(n.ageRange);
        existing.setAssetVersion(n.assetVersion);
        existing.setGameType(n.gameType);
        existing.setStatus(n.status);
        existing.setSortOrder(sortOrder);
        existing.setRemark(n.remark);
        existing.setUpdateTime(new Date());
        auditRecorder.record(tenantId, "config", "edit", "level", String.valueOf(existing.getId()),
            StrUtil.subPre(n.levelName, 100), truncateJson(beforeJson), snapshotJson(existing), "1", null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, FocusLevelStatusBo bo) {
        String tenantId = tenantId();
        if (id == null) {
            throw new ServiceException("关卡ID不能为空", 400);
        }
        if (bo == null || StrUtil.isBlank(bo.getStatus())) {
            throw new ServiceException("关卡状态不能为空", 400);
        }
        String status = StrUtil.trim(bo.getStatus());
        if (!STATUSES.contains(status)) {
            throw new ServiceException("关卡状态不合法（1上架 / 0下架）", 400);
        }
        FocusLevel existing = requireLevel(tenantId, id);
        if (Objects.equals(status, existing.getStatus())) {
            return;
        }
        String beforeJson = snapshotJson(existing);
        Date now = new Date();
        int rows = levelMapper.update(new FocusLevel(), Wrappers.<FocusLevel>lambdaUpdate()
            .eq(FocusLevel::getId, id)
            .eq(FocusLevel::getTenantId, tenantId)
            .eq(FocusLevel::getDelFlag, FocusConstants.DEL_FLAG_NORMAL)
            .set(FocusLevel::getStatus, status)
            .set(FocusLevel::getUpdateTime, now));
        if (rows == 0) {
            throw new ServiceException("关卡不存在或已删除", 404);
        }
        existing.setStatus(status);
        existing.setUpdateTime(now);
        auditRecorder.record(tenantId, "config", "status", "level", String.valueOf(id),
            StrUtil.subPre(existing.getLevelName(), 100), truncateJson(beforeJson), snapshotJson(existing),
            "1", null);
    }

    private FocusLevel requireLevel(String tenantId, Long id) {
        FocusLevel existing = levelMapper.selectOne(Wrappers.<FocusLevel>lambdaQuery()
            .eq(FocusLevel::getId, id)
            .eq(FocusLevel::getTenantId, tenantId)
            .eq(FocusLevel::getDelFlag, FocusConstants.DEL_FLAG_NORMAL));
        if (existing == null) {
            throw new ServiceException("关卡不存在", 404);
        }
        return existing;
    }

    private void ensureCodeUnique(String tenantId, String levelCode, Long excludeId) {
        Long count = levelMapper.selectCount(Wrappers.<FocusLevel>lambdaQuery()
            .eq(FocusLevel::getTenantId, tenantId)
            .eq(FocusLevel::getLevelCode, levelCode)
            .ne(excludeId != null, FocusLevel::getId, excludeId));
        if (count != null && count > 0) {
            throw new ServiceException("关卡编码已存在：" + levelCode, 400);
        }
    }

    private NormalizedLevel normalize(FocusLevelBo bo, FocusLevel existing) {
        if (bo == null) {
            throw new ServiceException("关卡信息不能为空", 400);
        }
        NormalizedLevel n = new NormalizedLevel();
        String code = requireText(bo.getLevelCode(), "关卡编码", 30);
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new ServiceException("关卡编码仅支持字母、数字、连字符与下划线", 400);
        }
        n.levelCode = code;
        n.levelName = requireText(bo.getLevelName(), "关卡名称", 50);
        n.dimensions = normalizeDimensions(tenantId(), bo.getDimensions());
        String difficulty = StrUtil.isBlank(bo.getDifficulty())
            ? (existing == null || StrUtil.isBlank(existing.getDifficulty()) ? "1" : existing.getDifficulty())
            : StrUtil.trim(bo.getDifficulty());
        if (!DIFFICULTIES.contains(difficulty)) {
            throw new ServiceException("难度只能为 1 L1 / 2 L2 / 3 L3", 400);
        }
        n.difficulty = difficulty;
        n.playDesc = trimSize(bo.getPlayDesc(), "玩法说明", 500);
        Integer duration = bo.getDurationSec();
        if (duration == null) {
            duration = existing == null || existing.getDurationSec() == null ? 180 : existing.getDurationSec();
        }
        if (duration < 10 || duration > 1800) {
            throw new ServiceException("建议时长（秒）须在 10–1800 之间", 400);
        }
        n.durationSec = duration;
        n.ageRange = trimSize(bo.getAgeRange(), "适用年龄", 20);
        String assetVersion = StrUtil.trimToNull(bo.getAssetVersion());
        if (assetVersion == null) {
            assetVersion = existing == null || StrUtil.isBlank(existing.getAssetVersion())
                ? "v1" : existing.getAssetVersion();
        }
        if (assetVersion.length() > 20 || !ASSET_VERSION_PATTERN.matcher(assetVersion).matches()) {
            throw new ServiceException("素材版本仅支持字母、数字、点、连字符与下划线且不超过 20 字", 400);
        }
        n.assetVersion = assetVersion;
        String gameType = StrUtil.trimToNull(bo.getGameType());
        if (gameType == null) {
            gameType = existing == null || StrUtil.isBlank(existing.getGameType())
                ? "find_symbol" : existing.getGameType();
        }
        if (!GAME_TYPES.contains(gameType)) {
            throw new ServiceException("训练工具不合法（find_symbol / memory_grid / schulte_grid / sound_match / go_nogo）", 400);
        }
        n.gameType = gameType;
        String status = StrUtil.trimToNull(bo.getStatus());
        if (status == null) {
            status = existing == null || StrUtil.isBlank(existing.getStatus())
                ? FocusConstants.LEVEL_STATUS_ON : existing.getStatus();
        }
        if (!STATUSES.contains(status)) {
            throw new ServiceException("关卡状态不合法（1上架 / 0下架）", 400);
        }
        n.status = status;
        n.remark = trimSize(bo.getRemark(), "备注", 200);
        return n;
    }

    private String normalizeDimensions(String tenantId, String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        Set<String> codes = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            String code = StrUtil.trimToNull(part);
            if (code != null) {
                codes.add(code);
            }
        }
        if (codes.isEmpty()) {
            return null;
        }
        for (String code : codes) {
            if (code.length() > 20) {
                throw new ServiceException("维度编码不能超过 20 字：" + code, 400);
            }
            Long count = dimensionMapper.selectCount(Wrappers.<FocusDimension>lambdaQuery()
                .eq(FocusDimension::getTenantId, tenantId)
                .eq(FocusDimension::getDimensionCode, code));
            if (count == null || count == 0) {
                throw new ServiceException("目标维度不存在：" + code, 400);
            }
        }
        return String.join(",", codes);
    }

    private String dimensionNamesOf(String dimensions, Map<String, String> names) {
        if (StrUtil.isBlank(dimensions)) {
            return null;
        }
        List<String> labels = new ArrayList<>();
        for (String part : dimensions.split(",")) {
            String code = StrUtil.trimToNull(part);
            if (code != null) {
                labels.add(names.getOrDefault(code, code));
            }
        }
        return labels.isEmpty() ? null : String.join("、", labels);
    }

    private Integer nextSortOrder(String tenantId) {
        List<Integer> sorts = levelMapper.selectList(Wrappers.<FocusLevel>lambdaQuery()
                .select(FocusLevel::getSortOrder)
                .eq(FocusLevel::getTenantId, tenantId)
                .eq(FocusLevel::getDelFlag, FocusConstants.DEL_FLAG_NORMAL))
            .stream().map(FocusLevel::getSortOrder).filter(Objects::nonNull)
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

    private String snapshotJson(FocusLevel level) {
        return truncateJson(JSONUtil.toJsonStr(level));
    }

    private String truncateJson(String json) {
        return StrUtil.subPre(json, AUDIT_JSON_MAX);
    }

    private String tenantId() {
        String t = TenantHelper.getTenantId();
        if (StrUtil.isBlank(t)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return t;
    }

    private static final class NormalizedLevel {
        private String levelCode;
        private String levelName;
        private String dimensions;
        private String difficulty;
        private String playDesc;
        private Integer durationSec;
        private String ageRange;
        private String assetVersion;
        private String gameType;
        private String status;
        private String remark;
    }
}