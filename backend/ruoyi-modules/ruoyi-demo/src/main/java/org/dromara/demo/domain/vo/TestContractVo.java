package org.dromara.demo.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.demo.domain.TestContract;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 测试复杂表单(合同)视图对象 test_contract
 */
@Data
@AutoMapper(target = TestContract.class)
public class TestContractVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private String contractNo;

    private String contractName;

    private String contractType;

    private String contractStatus;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date signDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date effectiveDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date expireDate;

    private Long signDeptId;

    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "signDeptId")
    private String signDeptName;

    private Long signerUserId;

    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "signerUserId")
    private String signerName;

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

    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "performUserId")
    private String performUserName;

    private String projectName;

    private String acceptMethod;

    private String riskLevel;

    private String archiveNo;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date archiveDate;

    private String renewFlag;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date renewRemindDate;

    private String attachmentDesc;

    private String remark;

    private Date createTime;

    private Long createBy;

    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

}
