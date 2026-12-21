package org.dromara.focus.domain.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.focus.domain.FocusAssessment;
import org.dromara.focus.domain.FocusAssessmentItem;
import org.dromara.focus.domain.FocusAssessTask;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusThresholdVersion;
import org.dromara.focus.mapper.FocusAssessTaskMapper;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusThresholdVersionMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 评估计分服务（DS03 / F3.5 / V08，DDD score(assessment)）。
 *
 * <p><b>计分口径（T11 落地，S2 验收记录留痕）：</b></p>
 * <ul>
 *   <li>结果等级折算系数：1 独立完成 = 1.0，2 提示下完成 = 0.6，3 未能完成 = 0，4 未评估不参与计分；</li>
 *   <li>同一任务多条有效明细时取系数平均值；任务得分 = 任务权重 weight × 平均系数；</li>
 *   <li>维度得分 = 该维度下各任务得分之和（保留 2 位小数）；总分 = 各维度得分之和（母版 9 维度任务权重合计 100）；</li>
 *   <li>阈值未校准（calibrated=0）时只输出表现分布标签（按 rulesJson.bands 的 max 分档），
 *       {@code gradeLabel} 固定为 null，不输出任何分级 / 诊断结论；</li>
 *   <li>只有评估复核通过（status=3）且阈值已校准，调用方才会展示 gradeLabel。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@RequiredArgsConstructor
@Component
public class AssessmentScoringService {

    /** 结果等级换算系数：1 独立完成 1.0 / 2 提示下完成 0.6 / 3 未能完成 0 / 4 未评估不参与 */
    private static final BigDecimal FACTOR_INDEPENDENT = new BigDecimal("1.00");
    private static final BigDecimal FACTOR_PROMPTED = new BigDecimal("0.60");
    private static final BigDecimal FACTOR_FAILED = BigDecimal.ZERO;
    private static final int SCORE_SCALE = 2;

    private final FocusDimensionMapper dimensionMapper;
    private final FocusAssessTaskMapper assessTaskMapper;
    private final FocusThresholdVersionMapper thresholdVersionMapper;

    /**
     * 按当前评估明细计算维度得分、总分与分布标签。
     *
     * @param assessment 评估聚合根（tenantId / thresholdVersionId / status 用于结果说明）
     * @param items      该评估全部明细（可含未评估 result_level=4）
     */
    public ScoreResult score(FocusAssessment assessment, List<FocusAssessmentItem> items) {
        String tenantId = assessment == null ? null : assessment.getTenantId();
        List<FocusDimension> dimensions = dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .orderByAsc(FocusDimension::getSortOrder)
            .orderByAsc(FocusDimension::getId));
        List<FocusAssessTask> tasks = assessTaskMapper.selectList(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getTenantId, tenantId)
            .orderByAsc(FocusAssessTask::getSortOrder)
            .orderByAsc(FocusAssessTask::getId));
        Map<String, List<FocusAssessTask>> tasksByDim = tasks.stream()
            .collect(Collectors.groupingBy(FocusAssessTask::getDimensionCode));
        Map<Long, List<FocusAssessmentItem>> validItemsByTask = (items == null ? List.<FocusAssessmentItem>of() : items)
            .stream()
            .filter(item -> item.getTaskId() != null && isScorable(item.getResultLevel()))
            .collect(Collectors.groupingBy(FocusAssessmentItem::getTaskId));

        Map<String, BigDecimal> dimScores = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (FocusDimension dimension : dimensions) {
            BigDecimal dimScore = BigDecimal.ZERO;
            List<FocusAssessTask> dimTasks = tasksByDim.getOrDefault(dimension.getDimensionCode(), new ArrayList<>());
            for (FocusAssessTask task : dimTasks) {
                List<FocusAssessmentItem> taskItems = validItemsByTask.get(task.getId());
                if (taskItems == null || taskItems.isEmpty()) {
                    continue;
                }
                BigDecimal factorSum = BigDecimal.ZERO;
                for (FocusAssessmentItem item : taskItems) {
                    factorSum = factorSum.add(factorOf(item.getResultLevel()));
                }
                BigDecimal avgFactor = factorSum.divide(new BigDecimal(taskItems.size()), 4, RoundingMode.HALF_UP);
                BigDecimal weight = task.getWeight() == null ? BigDecimal.ZERO : task.getWeight();
                dimScore = dimScore.add(weight.multiply(avgFactor));
            }
            dimScore = dimScore.setScale(SCORE_SCALE, RoundingMode.HALF_UP);
            dimScores.put(dimension.getDimensionCode(), dimScore);
            total = total.add(dimScore);
        }
        total = total.setScale(SCORE_SCALE, RoundingMode.HALF_UP);

        FocusThresholdVersion threshold = assessment == null || assessment.getThresholdVersionId() == null ? null
            : thresholdVersionMapper.selectById(assessment.getThresholdVersionId());
        boolean calibrated = threshold != null && "1".equals(threshold.getCalibrated());
        String distribution = resolveBandLabel(threshold == null ? null : threshold.getRulesJson(), total);
        String grade = calibrated ? distribution : null;
        return new ScoreResult(dimScores, total, calibrated, distribution, grade,
            threshold == null ? null : threshold.getVersionCode(),
            threshold == null ? null : threshold.getVersionName(),
            threshold == null ? null : threshold.getRulesJson());
    }

    /** 单个表现项参考得分 = 任务权重 × 结果系数（仅用于明细展示，不用于任务汇总） */
    public BigDecimal itemScore(FocusAssessTask task, String resultLevel) {
        if (task == null || task.getWeight() == null || !isScorable(resultLevel)) {
            return BigDecimal.ZERO.setScale(SCORE_SCALE, RoundingMode.HALF_UP);
        }
        return task.getWeight().multiply(factorOf(resultLevel)).setScale(SCORE_SCALE, RoundingMode.HALF_UP);
    }

    public static boolean isScorable(String resultLevel) {
        return "1".equals(resultLevel) || "2".equals(resultLevel) || "3".equals(resultLevel);
    }

    public static BigDecimal factorOf(String resultLevel) {
        if ("1".equals(resultLevel)) {
            return FACTOR_INDEPENDENT;
        }
        if ("2".equals(resultLevel)) {
            return FACTOR_PROMPTED;
        }
        return FACTOR_FAILED;
    }

    /**
     * 按 rulesJson.bands 中的 max 阈值定位表现分布标签；bands 仅字符串数组时无法分档返回 null。
     */
    private String resolveBandLabel(String rulesJson, BigDecimal totalScore) {
        if (StrUtil.isBlank(rulesJson) || totalScore == null) {
            return null;
        }
        try {
            JSONObject root = JSONUtil.parseObj(rulesJson);
            JSONArray bands = root.getJSONArray("bands");
            if (bands == null || bands.isEmpty()) {
                return null;
            }
            List<Band> numericBands = new ArrayList<>();
            for (Object band : bands) {
                if (band instanceof JSONObject obj) {
                    String name = obj.getStr("name");
                    BigDecimal max = obj.getBigDecimal("max");
                    if (StrUtil.isNotBlank(name) && max != null) {
                        numericBands.add(new Band(name, max));
                    }
                }
            }
            if (numericBands.isEmpty()) {
                return null;
            }
            numericBands.sort(Comparator.comparing(Band::max));
            for (Band band : numericBands) {
                if (totalScore.compareTo(band.max()) <= 0) {
                    return band.name();
                }
            }
            return numericBands.get(numericBands.size() - 1).name();
        } catch (Exception ignored) {
            return null;
        }
    }

    private record Band(String name, BigDecimal max) {
    }

    /**
     * 计分结果（DS03 值对象）。
     *
     * @param dimScores       维度编码 → 维度得分（按维度排序，缺明细维度为 0.00）
     * @param totalScore      总分
     * @param calibrated      阈值版本是否已校准
     * @param distributionLabel 表现分布标签（仅分布，不代表分级 / 诊断）
     * @param gradeLabel      分级标签（未校准、非已完成复核时由调用方 / 服务置空）
     * @param thresholdCode   阈值版本编码
     * @param thresholdName   阈值版本名称
     * @param thresholdRulesJson 阈值规则 JSON
     */
    public record ScoreResult(Map<String, BigDecimal> dimScores, BigDecimal totalScore, boolean calibrated,
                              String distributionLabel, String gradeLabel, String thresholdCode,
                              String thresholdName, String thresholdRulesJson) {
    }
}
