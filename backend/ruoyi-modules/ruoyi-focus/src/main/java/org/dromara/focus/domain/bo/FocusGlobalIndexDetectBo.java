package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 疑似重复检测入参（POST /focus/platform/global-index/detect）
 *
 * <p>匹配键姓名 + 手机号 + 出生日期必须完整（否则 40931）；监护人姓名、证件尾号4、
 * 区域码作为辅助键仅在 focus.global-index.assist-keys.enabled=true 时参与提示。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexDetectBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 姓名 */
    @Size(max = 50, message = "姓名不能超过 50 字")
    private String name;

    /** 监护人手机号 */
    @Size(max = 20, message = "手机号不能超过 20 位")
    private String phone;

    /** 出生日期 */
    private LocalDate birthDate;

    /** 辅助键：监护人姓名 */
    @Size(max = 50, message = "监护人姓名不能超过 50 字")
    private String guardianName;

    /** 辅助键：监护人证件尾号4位 */
    @Size(max = 4, message = "证件尾号仅允许 4 位")
    private String guardianIdTail4;

    /** 辅助键：行政区划码 */
    @Size(max = 20, message = "区域码不能超过 20 位")
    private String regionCode;

    /** 排除自身的主索引ID（详情页检测时传） */
    private Long excludeId;
}