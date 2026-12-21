package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 团队会议列表查询条件（GET /focus/meeting/list）
 *
 * @author aiep-focus
 */
@Data
public class FocusMeetingBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会议编号 */
    private String meetingNo;

    /** 计划ID */
    private Long planId;

    /** 儿童ID */
    private Long childId;

    /** 儿童姓名（模糊） */
    private String childName;

    /** 状态（1待补充纪要 2已归档） */
    private String status;

    /** 监护人是否参加（0否 1是） */
    private String guardianAttended;
}