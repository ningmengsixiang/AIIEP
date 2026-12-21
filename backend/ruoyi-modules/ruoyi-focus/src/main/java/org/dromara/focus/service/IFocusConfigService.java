package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusAssessTaskBo;
import org.dromara.focus.domain.bo.FocusDimensionBo;
import org.dromara.focus.domain.bo.FocusThresholdVersionBo;
import org.dromara.focus.domain.vo.FocusDimensionVo;
import org.dromara.focus.domain.vo.FocusThresholdVersionVo;

import java.util.List;

/**
 * 评估配置中心服务（维度 / 评估任务 / 阈值版本，F12.1 / F12.2 / T10）
 *
 * @author aiep-focus
 */
public interface IFocusConfigService {

    /** 维度与任务配置树（按维度排序，任务含是否被评估引用标记） */
    List<FocusDimensionVo> queryDimensionList(String keyword, String status);

    /** 新增维度 */
    Long addDimension(FocusDimensionBo bo);

    /** 修改维度（编码创建后不可修改） */
    void editDimension(FocusDimensionBo bo);

    /** 新增评估任务；同任务编码 + 新版本即为新建版本 */
    Long addTask(FocusAssessTaskBo bo);

    /** 修改评估任务；已被评估明细引用的任务不可修改，只能新建版本 */
    void editTask(FocusAssessTaskBo bo);

    /** 阈值版本列表（含 rules_json 与校准状态） */
    List<FocusThresholdVersionVo> queryThresholdList();

    /** 新增阈值版本（一律未校准） */
    Long addThreshold(FocusThresholdVersionBo bo);

    /** 标记阈值版本已校准（幂等；同步 rules_json.calibrated=true） */
    void calibrateThreshold(Long id);
}