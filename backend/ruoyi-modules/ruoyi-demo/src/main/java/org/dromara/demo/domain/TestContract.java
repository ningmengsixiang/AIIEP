package org.dromara.demo.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 测试复杂表单(合同)对象 test_contract
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("test_contract")
public class TestContract extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /**
     * 合同编号
     */
    private String contractNo;

    /**
     * 合同名称
     */
    private String contractName;

    /**
     * 合同类型
     */
    private String contractType;

    /**
     * 合同状态
     */
    private String contractStatus;

    /**
     * 签订日期
     */
    private Date signDate;

    /**
     * 生效日期
     */
    private Date effectiveDate;

    /**
     * 到期日期
     */
    private Date expireDate;

    /**
     * 签约部门
     */
    private Long signDeptId;

    /**
     * 签约人
     */
    private Long signerUserId;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 对方单位
     */
    private String partnerName;

    /**
     * 对方联系人
     */
    private String partnerContact;

    /**
     * 对方电话
     */
    private String partnerPhone;

    /**
     * 合同来源
     */
    private String contractSource;

    /**
     * 合同金额
     */
    private BigDecimal amount;

    /**
     * 税率(%)
     */
    private BigDecimal taxRate;

    /**
     * 含税金额
     */
    private BigDecimal taxAmount;

    /**
     * 付款方式
     */
    private String paymentMethod;

    /**
     * 付款周期
     */
    private String paymentCycle;

    /**
     * 首付款比例(%)
     */
    private BigDecimal firstPaymentRatio;

    /**
     * 质保金比例(%)
     */
    private BigDecimal warrantyRatio;

    /**
     * 发票类型
     */
    private String invoiceType;

    /**
     * 履约状态
     */
    private String performStatus;

    /**
     * 履约负责人
     */
    private Long performUserId;

    /**
     * 关联项目
     */
    private String projectName;

    /**
     * 验收方式
     */
    private String acceptMethod;

    /**
     * 风险等级
     */
    private String riskLevel;

    /**
     * 归档编号
     */
    private String archiveNo;

    /**
     * 归档日期
     */
    private Date archiveDate;

    /**
     * 是否续签
     */
    private String renewFlag;

    /**
     * 续签提醒日期
     */
    private Date renewRemindDate;

    /**
     * 附件说明
     */
    private String attachmentDesc;

    /**
     * 备注
     */
    private String remark;

    /**
     * 删除标志
     */
    @TableLogic
    private Long delFlag;

}
