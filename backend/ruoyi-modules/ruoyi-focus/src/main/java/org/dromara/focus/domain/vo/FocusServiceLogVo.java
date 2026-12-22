package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 救助服务记录 VO（T23）。
 *
 * @author aiep-focus
 */
@Data
public class FocusServiceLogVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long rescueId;
    private String rescueNo;
    private Long childId;
    private String childNo;
    private String childName;
    private LocalDate serviceDate;
    private String serviceItem;
    private Integer durationMin;
    private Long implementerId;
    private String implementerName;
    private String guardianConfirmed;
    private Date confirmTime;
    private String remark;
    private Date createTime;
}