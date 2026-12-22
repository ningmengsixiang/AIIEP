package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 救助服务记录查询 / 保存 BO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusServiceLogBo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long rescueId;
    private Long childId;
    private String childName;
    private String rescueNo;
    private LocalDate serviceDate;
    private LocalDate from;
    private LocalDate to;
    private String serviceItem;
    private Integer durationMin;
    private Long implementerId;
    private String guardianConfirmed;
    private String remark;
}