package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 新建全域主索引入参（POST /focus/platform/global-index）
 *
 * <p>匹配键（姓名 + 手机号 + 出生日期）由服务层校验，缺失统一返回 40931；
 * 命中疑似重复只返回脱敏候选并置标记，绝不自动合并。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexCreateBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 姓名（明文入参，服务端加密 + HMAC） */
    @Size(max = 50, message = "姓名不能超过 50 字")
    private String name;

    /** 监护人手机号（明文入参，服务端加密 + HMAC） */
    @Size(max = 20, message = "手机号不能超过 20 位")
    private String phone;

    /** 出生日期（匹配键） */
    private LocalDate birthDate;

    /** 监护人姓名（辅助键，仅用于人工复核参考） */
    @Size(max = 50, message = "监护人姓名不能超过 50 字")
    private String guardianName;

    /** 监护人证件尾号4位（辅助键，禁止传入完整证件号） */
    @Size(max = 4, message = "证件尾号仅允许 4 位")
    private String guardianIdTail4;

    /** 行政区划码（辅助键） */
    @Size(max = 20, message = "区域码不能超过 20 位")
    private String regionCode;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;
}