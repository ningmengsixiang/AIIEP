package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;
import java.util.Date;

/**
 * 知情同意记录（表 focus_consent_record，聚合根 ConsentRecord，F2.2）
 *
 * <p>状态：1 有效 / 2 已撤回 / 3 已过期 / 4 已变更。同一儿童同一时刻最多 1 条有效同意，
 * 新签署成功时旧的同儿童有效记录置为「已变更」。同意状态变更通过领域事件驱动
 * focus_child.consent_status 同事务同步。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_consent_record")
public class FocusConsentRecord extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 同意书编号（CT-YYMM-0001） */
    private String consentNo;

    /** 儿童ID */
    private Long childId;

    /** 类型（1初始 2续签 3范围变更） */
    private String consentType;

    /** 同意范围位串（1–512，见 focus_consent_scope 字典） */
    private Integer scope;

    /** 单项撤回记录 JSON（数组：scopeBit / scopeLabel / time / reason） */
    private String scopeWithdrawJson;

    /** 同意书模板版本 */
    private String versionNo;

    /** 签署人姓名 */
    private String signerName;

    /** 与儿童关系 */
    private String signerRelation;

    /** 签署方式（1电子 2纸质扫描） */
    private String signType;

    /** 签署时间 */
    private Date signTime;

    /** 有效期至 */
    private LocalDate expireDate;

    /** 状态（1有效 2已撤回 3已过期 4已变更） */
    private String status;

    /** 撤回原因 */
    private String withdrawReason;

    /** 撤回时间 */
    private Date withdrawTime;

    /** 同意书扫描件附件ID */
    private Long attachmentId;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}