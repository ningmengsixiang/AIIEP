package org.dromara.focus.domain.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/** 家庭任务列表 / 详情 VO（F17.2 / F17.4 / T32） */
@Data
public class FocusHomeTaskVo {
    private Long id;
    private String taskNo;
    private Long childId;
    private String childName;
    private String childNameMask;
    private String childNo;
    private Long iepPlanId;
    private String planNo;
    private Long goalId;
    private String goalNo;
    private String goalDesc;
    private Long issuerId;
    private String issuerName;
    private String sourceType;
    private String sourceLabel;
    private String title;
    private String description;
    private List<String> mediaIds;
    private List<String> imageIds;
    private List<String> videoIds;
    private String frequency;
    private Integer suggestDurationMin;
    private LocalDate dueDate;
    private String checkinRequire;
    private String status;
    private String statusLabel;
    private String batchId;
    private Long templateId;
    private String dataSource;
    private String dataSourceLabel;
    private Date createTime;
    private Date updateTime;
    /** 截止时间 dueDate 23:59:59 */
    private Date deadline;
    /** 超期后 48 小时补卡截止时间 */
    private Date lateDeadline;
    /** 当前是否处于超期 48 小时补卡窗口内 */
    private Boolean lateWindow;
    /** 是否可打卡（未打卡且未关闭 / 未超过补卡窗口） */
    private Boolean canCheckin;
    private Boolean canEdit;
    private Boolean canClose;
    private Boolean canComment;
    private Integer checkinCount;
    private Integer commentCount;
    /** 最近一次打卡摘要 */
    private Boolean hasCheckin;
    private String completion;
    private String completionLabel;
    private Date checkinAt;
    private Boolean isLate;
    private Boolean lateFlag;
    private Boolean commented;
    private List<FocusHomeTaskCheckinVo> checkins;
    private List<FocusHomeTaskCommentVo> comments;
    private List<FocusSupervisionAppointmentVo> appointments;
    /** 家长详情用：当前用户是否可操作（绑定有效） */
    private Boolean bound;
    /** 儿童家庭任务同意（位64）/ 督导同意（位512）是否有效 */
    private Boolean consentHomeTask;
    private Boolean consentSupervision;
}
