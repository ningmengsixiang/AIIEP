package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 儿童端训练准备页视图（GET /focus/child-api/train/{planItemId}，T18 / T19）。
 *
 * <p>仅返回当前操作人负责儿童、在训、同意有效（bit 1）且训练计划项生效无待确认变更的数据；
 * 只暴露关卡说明与训练准备信息，不输出评估得分、分级或内部审核字段。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusChildTrainDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long planItemId;
    private Long planId;
    private String planNo;
    private Integer planVersion;
    private Long childId;
    private String childName;
    private Long goalId;
    /** 关联短期目标说明（非目标类活动为空） */
    private String goalDesc;
    /** 非目标类活动说明 */
    private String activityDesc;
    private Long levelId;
    private String levelCode;
    private String levelName;
    private String levelDimensions;
    private String difficulty;
    private String playDesc;
    private String gameType;
    /** 训练工具名称（训练工具库） */
    private String toolName;
    /** 所属训练科目名称（训练科目库） */
    private String subjectName;
    private String assetVersion;
    /** 关卡素材时长（秒） */
    private Integer levelDurationSec;
    /** 本次训练计划时长（分钟） */
    private Integer minutes;
    /** 当前机构生效的单次时长上限（分钟，最高 30） */
    private Integer maxMinutes;
    /** 需成人陪同提示 */
    private Boolean adultCompanionRequired;
    private String adultCompanionNotice;
}