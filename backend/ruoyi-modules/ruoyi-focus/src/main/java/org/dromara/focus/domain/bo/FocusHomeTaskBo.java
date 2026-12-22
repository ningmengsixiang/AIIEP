package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/** 家庭任务管理端列表查询条件（GET /focus/family/task/list） */
@Data
public class FocusHomeTaskBo implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long childId;
    private Long goalId;
    /** 状态（0待打卡 1待点评 2已点评 3已过期 4已关闭） */
    private String status;
    /** 来源（1治疗师/医师 2学校教师简版） */
    private String sourceType;
    private String dueDateFrom;
    private String dueDateTo;
    /** 任务编号 / 名称 / 儿童姓名 */
    private String keyword;
}
