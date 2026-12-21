package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 计划版本差异对比（GET /focus/plan/compare，F4.7 / AC-07）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanCompareVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long oldId;
    private Long newId;
    private String oldPlanNo;
    private String newPlanNo;
    private Integer oldVersionNo;
    private Integer newVersionNo;
    private String oldStatus;
    private String newStatus;
    private String childName;
    private String planType;

    private List<FocusPlanCompareFieldVo> basicDiffs = new ArrayList<>();
    private List<FocusPlanCompareItemVo> goalDiffs = new ArrayList<>();
    private List<FocusPlanCompareItemVo> serviceDiffs = new ArrayList<>();

    private Integer goalAddedCount;
    private Integer goalRemovedCount;
    private Integer goalChangedCount;
    private Integer serviceAddedCount;
    private Integer serviceRemovedCount;
    private Integer serviceChangedCount;
    private Integer basicChangedCount;
}