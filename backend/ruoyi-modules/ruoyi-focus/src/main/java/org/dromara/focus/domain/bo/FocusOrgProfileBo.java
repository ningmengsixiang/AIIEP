package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 机构资料编辑入参（F1.1 机构资料）
 *
 * @author aiep-focus
 */
@Data
public class FocusOrgProfileBo implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "机构名称不能为空")
    @Size(max = 100, message = "机构名称不能超过 100 字")
    private String orgName;

    /** 1特教学校 2定点康复机构 3康复医院 4康复医疗中心 5其他 */
    @NotBlank(message = "机构类型不能为空")
    private String orgType;

    /** 0非定点 1一级 2二级 3三级 */
    private String levelCode;

    @Size(max = 50, message = "许可证号不能超过 50 字")
    private String licenseNo;

    @Size(max = 50, message = "定点协议编号不能超过 50 字")
    private String agreementNo;

    private LocalDate agreementStart;

    private LocalDate agreementEnd;

    @Size(max = 50, message = "负责人不能超过 50 字")
    private String legalPerson;

    @Size(max = 50, message = "联系人不能超过 50 字")
    private String contactName;

    @Size(max = 30, message = "联系电话不能超过 30 字")
    private String contactPhone;

    @Size(max = 200, message = "地址不能超过 200 字")
    private String address;

    @Size(max = 500, message = "简介不能超过 500 字")
    private String intro;
}
