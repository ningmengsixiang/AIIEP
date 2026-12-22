package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 合并回滚结果
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexRollbackVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long mergeAuditId;

    private Long primaryId;

    private Long secondaryId;

    private String secondaryGlobalNo;

    /** 恢复为有效的挂接数 */
    private Integer restoredLinkCount;
}