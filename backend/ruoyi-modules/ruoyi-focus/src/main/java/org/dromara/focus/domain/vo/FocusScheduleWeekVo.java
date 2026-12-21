package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 排课周视图（GET /focus/schedule/week）
 *
 * @author aiep-focus
 */
@Data
public class FocusScheduleWeekVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDate weekStart;
    private LocalDate weekEnd;
    private Integer total;
    /** 已点名（attendance != 0）条数 */
    private Integer checkedCount;
    /** 到场（含迟到）条数 */
    private Integer presentCount;
    private List<FocusScheduleVo> items = new ArrayList<>();
}
