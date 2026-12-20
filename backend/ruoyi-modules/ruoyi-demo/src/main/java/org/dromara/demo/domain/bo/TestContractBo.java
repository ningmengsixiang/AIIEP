package org.dromara.demo.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.demo.domain.TestContract;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 测试复杂表单(合同)业务对象 test_contract
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = TestContract.class, reverseConvertGenerate = false)
public class TestContractBo extends BaseEntity {

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    @NotBlank(message = "合同编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String contractNo;

    @NotBlank(message = "合同名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String contractName;

    private String contractType;

    private String contractStatus;

    private LocalDate signDate;

    private LocalDate effectiveDate;

    private LocalDate expireDate;

    private Long signDeptId;

    private Long signerUserId;

    private String contactPhone;

    private String partnerName;

    private String partnerContact;

    private String partnerPhone;

    private String contractSource;

    private BigDecimal amount;

    private BigDecimal taxRate;

    private BigDecimal taxAmount;

    private String paymentMethod;

    private String paymentCycle;

    private BigDecimal firstPaymentRatio;

    private BigDecimal warrantyRatio;

    private String invoiceType;

    private String performStatus;

    private Long performUserId;

    private String projectName;

    private String acceptMethod;

    private String riskLevel;

    private String archiveNo;

    private LocalDate archiveDate;

    private String renewFlag;

    private LocalDate renewRemindDate;

    private String attachmentDesc;

    private String remark;

    /**
     * 签订日期起(查询用)
     */
    private String beginSignDate;

    /**
     * 签订日期止(查询用)
     */
    private String endSignDate;

}
