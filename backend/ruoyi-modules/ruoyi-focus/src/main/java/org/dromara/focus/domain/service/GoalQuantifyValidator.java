package org.dromara.focus.domain.service;

import cn.hutool.core.util.StrUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusIepGoal;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 目标量化与文本合规校验器（DS05，R07 / F4.4 / AC-08）。
 *
 * <ul>
 *   <li>短期目标六项量化字段：基线值、目标值、测量方式、评量频次、责任人、起止日期；</li>
 *   <li>禁用词：治愈 / 根治 / 疗效 / 包治 / 药到病除 / 痊愈（40022）；</li>
 *   <li>草稿保存仅做禁用词与日期顺序校验，提交时再做六字段齐全校验（便于草稿暂存并在提交时定位缺失字段，满足 AC-08）。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Component
public class GoalQuantifyValidator {

    /** 医疗化 / 诊断化禁用词（与 PRD F4.4、DDD DS05 对齐） */
    private static final List<String> FORBIDDEN_WORDS = List.of("治愈", "根治", "疗效", "包治", "药到病除", "痊愈");

    /**
     * 校验任意文本不含禁用词；命中抛 40022。
     */
    public void assertTextClean(String... texts) {
        if (texts == null) {
            return;
        }
        for (String text : texts) {
            if (StrUtil.isBlank(text)) {
                continue;
            }
            for (String word : FORBIDDEN_WORDS) {
                if (text.contains(word)) {
                    throw FocusErrorCode.TEXT_FORBIDDEN_WORD.exception(word);
                }
            }
        }
    }

    /**
     * 草稿保存校验：禁用词 + 起止日期顺序（短期目标允许暂存未填全的量化字段）。
     */
    public void validateDraft(FocusIepGoal goal) {
        if (goal == null) {
            return;
        }
        assertTextClean(goal.getGoalDesc(), goal.getBaselineValue(), goal.getTargetValue(),
            goal.getMeasureFreq(), goal.getRemark());
        if (goal.getStartDate() != null && goal.getEndDate() != null
            && goal.getEndDate().isBefore(goal.getStartDate())) {
            throw new ServiceException("目标结束日期不能早于开始日期", 400);
        }
    }

    /**
     * 提交审核校验：短期目标必须六项量化字段齐全，缺失返回 40021 并列出缺失字段。
     */
    public void validateForSubmit(FocusIepGoal goal) {
        validateDraft(goal);
        if (!FocusConstants.GOAL_TYPE_SHORT.equals(goal.getGoalType())) {
            return;
        }
        List<String> missing = missingFields(goal);
        if (!missing.isEmpty()) {
            throw FocusErrorCode.GOAL_QUANTIFY_MISSING.exception(String.join("、", missing));
        }
    }

    /**
     * 返回短期目标缺失的量化字段名列表（供提交校验与前端定位复用）。
     */
    public List<String> missingFields(FocusIepGoal goal) {
        List<String> missing = new ArrayList<>();
        if (goal == null) {
            return missing;
        }
        if (StrUtil.isBlank(goal.getBaselineValue())) {
            missing.add("基线值");
        }
        if (StrUtil.isBlank(goal.getTargetValue())) {
            missing.add("目标值");
        }
        if (StrUtil.isBlank(goal.getMeasureMethod())) {
            missing.add("测量方式");
        }
        if (StrUtil.isBlank(goal.getMeasureFreq())) {
            missing.add("评量频次");
        }
        if (goal.getOwnerUserId() == null) {
            missing.add("责任人");
        }
        if (goal.getStartDate() == null || goal.getEndDate() == null) {
            missing.add("起止日期");
        }
        return missing;
    }
}