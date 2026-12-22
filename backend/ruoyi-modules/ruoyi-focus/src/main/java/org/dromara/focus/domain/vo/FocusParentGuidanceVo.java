package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** 家长端指导库 VO（只暴露已上架内容，不含内部审核字段） */
@Data
public class FocusParentGuidanceVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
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
    private Integer viewCount;
    private String isAiGenerated;
    private String aiFlag;
    private Date updateTime;
}
