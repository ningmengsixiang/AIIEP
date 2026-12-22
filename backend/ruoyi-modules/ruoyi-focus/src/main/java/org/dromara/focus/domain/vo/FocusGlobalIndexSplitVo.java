package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 拆分结果（恢复原主索引或新建独立主索引）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexSplitVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 拆分方式：ORIGINAL 恢复原主索引 / NEW_INDEX 新建独立主索引 */
    private String mode;

    private Long currentGlobalId;

    private Long linkId;

    /** 拆分后生效的主索引ID */
    private Long targetGlobalId;

    private String targetGlobalNo;

    /** 恢复的原挂接ID（mode=ORIGINAL 时有值） */
    private Long restoredLinkId;

    /** 新建的有效挂接ID（mode=NEW_INDEX 时有值） */
    private Long newLinkId;
}