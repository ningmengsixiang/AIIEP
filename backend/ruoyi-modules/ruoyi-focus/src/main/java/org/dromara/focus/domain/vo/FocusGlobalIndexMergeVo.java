package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 合并结果：返回审计快照ID，供后续回滚定位
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexMergeVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 合并审计行ID（回滚快照关联键） */
    private Long mergeAuditId;

    private Long primaryId;

    private String primaryGlobalNo;

    private Long secondaryId;

    private String secondaryGlobalNo;

    /** 迁移的有效挂接数 */
    private Integer movedLinkCount;

    /** 快照明细行数（root + links） */
    private Integer snapshotRowCount;
}