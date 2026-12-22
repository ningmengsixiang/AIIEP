package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.encrypt.annotation.EncryptField;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;
import java.util.Date;

/**
 * 儿童主档（表 focus_child，聚合根 Child）
 *
 * <p>敏感字段（证件号 / 监护人姓名 / 监护人手机号）通过 {@link EncryptField} 加密存储，
 * 实体在内存中为明文，出参 VO 一律脱敏（F2.1 / SDD 敏感数据与审计）。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_child")
public class FocusChild extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 儿童编号（C-000001） */
    private String childNo;

    /** 姓名 */
    private String name;

    /** 性别（0未知 1男 2女） */
    private String gender;

    /** 出生日期 */
    private LocalDate birthDate;

    /** 证件类型（1身份证 2残疾证 3诊断证明 4其他） */
    private String certType;

    /** 证件号（加密） */
    @EncryptField
    private String certNoEnc;

    /** 障碍类别标签（字典 focus_disability_type，逗号分隔） */
    private String disabilityTags;

    /** 监护人姓名（加密） */
    @EncryptField
    private String guardianNameEnc;

    /** 与儿童关系 */
    private String guardianRelation;

    /** 监护人手机号（加密） */
    @EncryptField
    private String guardianPhoneEnc;

    /** 归属部门/班级ID */
    private Long deptId;

    /** 班级名称 */
    private String className;

    /** 主责教师/治疗师用户ID */
    private Long primaryUserId;

    /** 状态（1在训 2暂停 3结案 4归档 0作废） */
    private String status;

    /** 同意状态（0无 1有效 2已过期 3已撤回） */
    private String consentStatus;

    /** 救助资格（0否 1是 2待申请） */
    private String rescueEligible;

    /** 入训日期 */
    private LocalDate intakeDate;

    /** 来源（1机构登记 2转介转入，2.0 扩展 3筛查 4学校） */
    private String source;

    /** 2.0 全域主索引ID（挂接后回填） */
    private Long glId;

    /** 2.0 主索引挂接状态（0未挂接 1已挂接） */
    private String indexLinkStatus;

    /** 2.0 主监护人ID */
    private Long primaryGuardianId;

    /** 结案原因 */
    private String closeReason;

    /** 结案时间 */
    private Date closeTime;

    /** 归档时间 */
    private Date archiveTime;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}