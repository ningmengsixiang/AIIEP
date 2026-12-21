package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 儿童端评估任务卡（单个评估任务项，获取自维度任务配置）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildTaskItemVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评估任务ID */
    private Long taskId;
    /** 维度编码 */
    private String dimensionCode;
    /** 维度名称 */
    private String dimensionName;
    /** 任务编码 */
    private String taskCode;
    /** 任务名称 */
    private String taskName;
    /** 指导语 */
    private String guideText;
    /** 可选结果等级（配置值，如 1,2,3,4） */
    private String resultOptions;
}
