package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 按合并审计快照回滚入参（POST /focus/platform/global-index/rollback）
 *
 * <p>mergeAuditId 与 secondaryId 至少提供一项：优先使用 mergeAuditId；
 * 仅给 secondaryId 时自动定位该主索引最近一次成功合并审计。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexRollbackBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 合并审计行ID */
    private Long mergeAuditId;

    /** 被合并主索引ID（可选，用于定位最近一次合并快照） */
    private Long secondaryId;

    /** 回滚原因（必填） */
    @NotBlank(message = "回滚原因不能为空")
    @Size(max = 500, message = "回滚原因不能超过 500 字")
    private String reason;
}