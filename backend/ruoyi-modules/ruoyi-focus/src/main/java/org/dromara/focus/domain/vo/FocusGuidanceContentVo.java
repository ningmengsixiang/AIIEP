package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** 居家干预指导库 VO（T33） */
@Data
public class FocusGuidanceContentVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String contentNo;
    private String title;
    private String dimension;
    private String dimensionLabel;
    private Integer ageMin;
    private Integer ageMax;
    private String ageRange;
    private List<String> sceneTags = new ArrayList<>();
    private String contentType;
    private String contentTypeLabel;
    private List<String> mediaIds = new ArrayList<>();
    private List<String> mediaUrls = new ArrayList<>();
    private String body;
    private String status;
    private String statusLabel;
    private Long authorId;
    private String authorName;
    private Long reviewerId;
    private String reviewerName;
    private Integer viewCount;
    private String isAiGenerated;
    private String aiFlag;
    private Boolean canEdit;
    private Boolean canSubmit;
    private Boolean canApprove;
    private Boolean canOffline;
    private Date createTime;
    private Date updateTime;
}
