package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 儿童详情内的在训计划摘要（focus_iep_plan 只读快照，T14 落地前由 JdbcTemplate 查询）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildPlanBriefVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String planNo;
    private String planType;
    private String versionNo;
    private String status;
    private LocalDate cycleStart;
    private LocalDate cycleEnd;
    private String isCurrent;
}
