package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 转介登记 / 修改入参（POST / PUT /focus/referral，F2.4）
 *
 * @author aiep-focus
 */
@Data
public class FocusReferralSaveBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 转介ID（修改时必填） */
    private Long id;

    /** 儿童ID */
    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 方向（1 转入 / 2 转出） */
    @NotBlank(message = "转介方向不能为空")
    private String direction;

    /** 来源机构 */
    @Size(max = 100, message = "来源机构不能超过 100 字")
    private String fromOrg;

    /** 去向机构 */
    @Size(max = 100, message = "去向机构不能超过 100 字")
    private String toOrg;

    /** 安置方式（1 随班就读 2 特教学校 3 送教上门 4 康复机构 5 其他） */
    private String placementType;

    /** 转介原因 */
    @Size(max = 500, message = "转介原因不能超过 500 字")
    private String reason;

    /** 转介材料清单（JSON 数组字符串，如 ["诊断证明","评估报告"]） */
    private String materialsJson;

    /** 转介时间（格式 yyyy-MM-dd HH:mm:ss；留空取当前时间） */
    private Date referralTime;
}