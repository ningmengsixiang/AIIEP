package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 人工复核合并主索引入参（POST /focus/platform/global-index/merge，AC-61）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexMergeBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 保留的主索引ID */
    @NotNull(message = "主索引ID不能为空")
    private Long primaryId;

    /** 被合并的主索引ID */
    @NotNull(message = "被合并主索引ID不能为空")
    private Long secondaryId;

    /** 合并原因（必填，写入审计与快照） */
    @NotBlank(message = "合并原因不能为空")
    @Size(max = 500, message = "合并原因不能超过 500 字")
    private String reason;
}