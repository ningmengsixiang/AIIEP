package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 排课新增 / 修改入参（POST / PUT /focus/schedule）
 *
 * @author aiep-focus
 */
@Data
public class FocusScheduleBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long childId;
    private Long planItemId;
    private LocalDate planDate;
    private String startTime;
    private String endTime;
    private Long implementerId;
    private String place;
    private String remark;
}
