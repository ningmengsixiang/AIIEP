package org.dromara.focus.domain.service;

import cn.hutool.json.JSONObject;

import java.time.LocalDate;

/**
 * 报告快照领域服务（DS09 ReportSnapshotService，F8.1 / T21）。
 *
 * <p>按计划、阶段评量、周期组装：儿童信息、评估维度画像（基线 vs 当前雷达）、目标达成逐项、
 * 训练统计、趋势（提高 / 持平 / 下降）、建议模板、来源标识与合规声明。数据不齐备抛 40907。</p>
 *
 * @author aiep-focus
 */
public interface ReportSnapshotService {

    /**
     * 构建报告快照。
     *
     * @param childId     儿童ID
     * @param planId      计划ID
     * @param reviewId    阶段评量ID（须为已确认状态）
     * @param periodStart 周期开始日期
     * @param periodEnd   周期结束日期
     * @return 快照 JSON 对象
     */
    JSONObject build(Long childId, Long planId, Long reviewId, LocalDate periodStart, LocalDate periodEnd);
}