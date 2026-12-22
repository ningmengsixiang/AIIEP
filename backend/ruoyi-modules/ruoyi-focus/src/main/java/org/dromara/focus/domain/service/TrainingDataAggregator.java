package org.dromara.focus.domain.service;

import org.dromara.focus.domain.vo.FocusTrainingPeriodSummaryVo;

import java.time.LocalDate;

/**
 * 训练数据聚合领域服务（DS08 TrainingDataAggregator，F7.3 / T20）。
 *
 * <p>供周 / 月报聚合与报告快照复用：训练次数、累计时长、出勤率、维度时长占比、目标进度。</p>
 */
public interface TrainingDataAggregator {

    /** 按闭区间日期聚合（from / to 为空表示不限） */
    FocusTrainingPeriodSummaryVo aggregate(Long childId, LocalDate from, LocalDate to);

    /** 按周期聚合（periodType=week 取周一至周日，month 取自然月；anchor 缺省今天） */
    FocusTrainingPeriodSummaryVo periodSummary(Long childId, String periodType, String anchor);
}