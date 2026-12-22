package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 儿童 360 时间轴出参（F19.2 / AC-62 / T30）。
 *
 * @author aiep-focus
 */
@Data
public class FocusTimelineVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 顶部儿童概要（脱敏） */
    private Long childId;
    private String childNo;
    private String childNameMask;
    private String gender;
    private LocalDate birthDate;
    private Integer age;
    private String status;
    private String statusLabel;
    private String consentStatus;
    private String consentStatusLabel;
    private Long globalId;
    private String globalNo;
    private Boolean indexLinked;

    /** 9 类事件元数据（type / label / aliases） */
    private List<Map<String, Object>> types;
    /** 类型或别名归一后的筛选条件 */
    private List<String> selectedTypes;
    private Date beginTime;
    private Date endTime;

    private List<FocusTimelineEventVo> events;
    /** 各类型事件数（筛选前口径，便于前端展示徽标） */
    private Map<String, Integer> typeCounts;
    private Integer total;
    private Integer ownCount;
    private Integer crossOrgCount;
    private Integer placeholderCount;
    /** 跨机构汇总：linkedOrgCount / sharedOrgCount / unsharedOrgCount / orgs（仅已共享机构返回名称） */
    private Map<String, Object> crossOrgSummary;
    private Boolean truncated;
    private Date generatedAt;
}