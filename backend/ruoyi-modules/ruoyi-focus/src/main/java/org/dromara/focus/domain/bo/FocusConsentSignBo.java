package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 签署知情同意入参（POST /focus/consent，F2.2）
 *
 * <p>scope 为同意项位串：1 评估与训练数据 / 2 影像与眼动数据 / 4 向转介机构共享；
 * 逐项来自监护人勾选，未勾选项为 0（影像位不得默认勾选）。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusConsentSignBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 儿童ID */
    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 同意范围位串（1 评估训练数据 / 2 影像眼动 / 4 对外共享 / 8 筛查视频 / 16 辅助检查 / 32 数疗与AI对话 / 64 家庭任务与打卡 / 128 课堂观察与融合教育 / 256 跨机构共享升级 / 512 远程督导） */
    @NotNull(message = "同意范围不能为空")
    @Min(value = 1, message = "至少勾选一项同意内容")
    private Integer scope;

    /** 类型（1初始 2续签 3范围变更；留空按历史记录自动判定） */
    private String consentType;

    /** 同意书模板版本（留空取当前启用的同意书模板版本） */
    @Size(max = 20, message = "模板版本不能超过 20 字")
    private String versionNo;

    /** 签署人姓名 */
    @NotBlank(message = "签署人姓名不能为空")
    @Size(max = 50, message = "签署人姓名不能超过 50 字")
    private String signerName;

    /** 与儿童关系 */
    @Size(max = 20, message = "与儿童关系不能超过 20 字")
    private String signerRelation;

    /** 签署方式（1电子 2纸质扫描） */
    private String signType;

    /** 签署时间（格式 yyyy-MM-dd HH:mm:ss；留空取当前时间） */
    private Date signTime;

    /** 有效期至 */
    @NotNull(message = "有效期至不能为空")
    private LocalDate expireDate;

    /** 同意书扫描件附件ID */
    private Long attachmentId;

    /** 备注 */
    @Size(max = 500, message = "备注不能超过 500 字")
    private String remark;
}