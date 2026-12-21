package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 儿童档案入参（新增 / 编辑 / 列表筛选共用，F2.1）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID（编辑必填） */
    private Long id;

    /** 儿童编号（列表筛选，前缀匹配） */
    @Size(max = 20, message = "儿童编号不能超过 20 字")
    private String childNo;

    /** 姓名 */
    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名不能超过 50 字")
    private String name;

    /** 性别（0未知 1男 2女） */
    @NotBlank(message = "性别不能为空")
    private String gender;

    /** 出生日期 */
    @NotNull(message = "出生日期不能为空")
    private LocalDate birthDate;

    /** 证件类型（1身份证 2残疾证 3诊断证明 4其他） */
    private String certType;

    /** 证件号（明文入参，服务端加密存储） */
    @Size(max = 64, message = "证件号不能超过 64 位")
    private String certNo;

    /** 障碍类别标签（字典 focus_disability_type，逗号分隔） */
    @Size(max = 100, message = "障碍类别标签不能超过 100 字")
    private String disabilityTags;

    /** 监护人姓名（明文入参，服务端加密存储） */
    @Size(max = 50, message = "监护人姓名不能超过 50 字")
    private String guardianName;

    /** 与儿童关系 */
    @Size(max = 20, message = "与儿童关系不能超过 20 字")
    private String guardianRelation;

    /** 监护人手机号（明文入参，服务端加密存储） */
    @Size(max = 20, message = "监护人手机号不能超过 20 位")
    private String guardianPhone;

    /** 归属部门/班级ID（新增必填） */
    private Long deptId;

    /** 班级名称 */
    @Size(max = 50, message = "班级名称不能超过 50 字")
    private String className;

    /** 主责教师/治疗师用户ID（仅新增时建立主责关系；编辑走 /members） */
    private Long primaryUserId;

    /** 救助资格（0否 1是 2待申请） */
    private String rescueEligible;

    /** 入训日期 */
    private LocalDate intakeDate;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;

    /** 状态筛选（1在训 2暂停 3结案 4归档 0作废） */
    private String status;

    /** 同意状态筛选（0无 1有效 2已过期 3已撤回） */
    private String consentStatus;
}