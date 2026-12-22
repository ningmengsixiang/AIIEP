package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 主索引挂接档案行（机构与儿童信息脱敏）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexLinkVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 挂接ID（focus_child_index_link.id） */
    private Long linkId;

    private Long globalId;

    /** 机构租户编号 */
    private String tenantId;

    /** 机构名称 */
    private String tenantName;

    private Long childId;

    /** 机构内儿童编号 */
    private String childNo;

    /** 儿童姓名（脱敏） */
    private String childNameMask;

    /** 来源（1筛查 2机构建档 3学校） */
    private String sourceType;

    /** 状态（1有效 2已拆分 3已回滚） */
    private String linkStatus;

    private Date linkedAt;

    private Date unlinkedAt;

    private Long operatorId;

    private String remark;
}