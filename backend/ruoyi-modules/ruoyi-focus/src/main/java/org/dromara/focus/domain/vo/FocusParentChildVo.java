package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/** 家长端已绑定儿童（仅本人绑定，姓名脱敏） */
@Data
public class FocusParentChildVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long bindingId;
    private Long childId;
    private String childNo;
    /** 脱敏姓名（时**） */
    private String nameMask;
    private String gender;
    private String genderLabel;
    private LocalDate birthDate;
    private Integer age;
    /** 儿童状态（1在训 2暂停 3结案 4归档 0作废） */
    private String childStatus;
    private String childStatusLabel;
    /** 儿童所属机构名称 */
    private String institutionName;
    private String bindSource;
    private String bindSourceLabel;
    private Boolean isPrimary;
    private String isPrimaryLabel;
    private String status;
    private String statusLabel;
    private Date bindAt;
    private Date unbindAt;
    private String unbindReason;
    private List<String> permissions;
    private List<String> permissionLabels;
}