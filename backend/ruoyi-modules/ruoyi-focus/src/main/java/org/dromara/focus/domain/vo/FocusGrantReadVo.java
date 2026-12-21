package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 跨机构只读返回（GET /focus/data-grant/read/{childId}?scope=）
 *
 * <p>仅填充本次请求 scope 对应的数据段：1 档案摘要 → {@code summary}；
 * 2 评估 → {@code assessments}；4 计划 → {@code plans}；8 报告 → {@code reports}。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusGrantReadVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String grantNo;
    private Long childId;
    private String childName;
    private String fromTenantId;
    private String fromTenantName;
    /** 本次读取的范围位（1 / 2 / 4 / 8） */
    private Integer scope;
    private String scopeLabel;
    private Date expireTime;
    private Date readAt;

    /** scope=1 档案摘要 */
    private Map<String, Object> summary;
    /** scope=2 评估列表 */
    private List<Map<String, Object>> assessments;
    /** scope=4 计划列表 */
    private List<Map<String, Object>> plans;
    /** scope=8 报告列表 */
    private List<Map<String, Object>> reports;
}