package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 计划支持服务视图对象
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanServiceVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long planId;
    private String serviceType;
    private String serviceName;
    private String freqDesc;
    private Integer durationMin;
    private String provider;
    private String place;
    private LocalDate startDate;
    private LocalDate endDate;
    private String remark;
}