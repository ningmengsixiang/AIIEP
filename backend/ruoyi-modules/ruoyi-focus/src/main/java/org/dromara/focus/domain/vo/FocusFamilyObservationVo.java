package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** 家庭观察 VO（管理端 / 家长端共用，T33） */
@Data
public class FocusFamilyObservationVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long childId;
    private String childNo;
    private String childNameMask;
    private Long guardianId;
    private String guardianNameMask;
    private String scene;
    private String sceneLabel;
    private List<String> behaviorTags = new ArrayList<>();
    private List<String> behaviorLabels = new ArrayList<>();
    private String freqOrDuration;
    private String contextDesc;
    private List<String> photoFileIds = new ArrayList<>();
    private List<String> photoUrls = new ArrayList<>();
    private String status;
    private String statusLabel;
    private Long reviewerId;
    private String reviewerName;
    private String reviewComment;
    private Long mirrorObservationId;
    private String dataSource;
    private Boolean canReview;
    private Date createTime;
    private Date updateTime;
}
