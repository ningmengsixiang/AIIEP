package org.dromara.business.domain;

import java.math.BigDecimal;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import org.dromara.common.tenant.core.TenantEntity;

/**
 * 采购申请 biz_purchase_request(业务单据,经 businessKey 与流程关联)
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_purchase_request")
public class PurchaseRequest extends TenantEntity {

    /** 申请ID */
    private Long id;

    /** 申请单号(业务标识,流程 businessKey) */
    private String requestNo;

    /** 申请标题 */
    @NotBlank(message = "申请标题不能为空")
    @Size(max = 100, message = "申请标题不能超过100个字符")
    private String title;

    /** 采购类别 */
    @Size(max = 20, message = "采购类别不能超过20个字符")
    private String category;

    /** 采购金额 */
    @NotNull(message = "采购金额不能为空")
    @DecimalMin(value = "0.01", message = "采购金额必须大于0")
    private BigDecimal amount;

    /** 建议供应商 */
    @Size(max = 100, message = "建议供应商不能超过100个字符")
    private String supplier;

    /** 用途说明 */
    @Size(max = 500, message = "用途说明不能超过500个字符")
    private String reason;

    /** 申请人用户ID */
    private Long applicantId;

    /** 申请人姓名 */
    private String applicantName;

    /** 申请人部门 */
    private String deptName;

    /** 流程实例ID */
    private String processInstanceId;

    /** 状态(0草稿 1审批中 2已通过 3已终止) */
    private String status;

    /** 预算核减意见(财务节点在预算校验页签填写) */
    @Size(max = 500, message = "预算核减意见不能超过500个字符")
    private String budgetOpinion;

    /** 预算校对人(用户ID) */
    private String budgetCheckBy;

    /** 预算校对人昵称(非持久化字段:按用户ID解析供展示) */
    @TableField(exist = false)
    private String budgetCheckName;

    /** 预算校对时间 */
    private Date budgetCheckTime;

    /** 备注 */
    private String remark;

    /** 当前是否可编辑(非持久化字段:草稿或流程停在发起人节点) */
    @TableField(exist = false)
    private Boolean editable;

    /** 当前登录人可办理的任务ID(非持久化字段:业务列表"处理"入口) */
    @TableField(exist = false)
    private String handleTaskId;

    /** 当前流程节点名称(非持久化字段:审批中单据的状态列展示) */
    @TableField(exist = false)
    private String currentNodeName;
}
