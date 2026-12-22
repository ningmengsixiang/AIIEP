package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 主索引挂接（表 focus_child_index_link，平台级，tenant.excludes）
 *
 * <p>{@code tenant_id} 存挂接档案所属机构租户，同一租户同一儿童仅允许 1 条有效挂接
 * （link_status=1）；合并时旧挂接标 3 并复制到主索引，拆分时标 2。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_child_index_link")
public class FocusChildIndexLink extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID（对外即 linkId） */
    @TableId(value = "id")
    private Long id;

    /** 挂接档案所属机构租户编号 */
    private String tenantId;

    /** 主索引ID */
    private Long globalId;

    /** 机构内儿童ID */
    private Long childId;

    /** 来源（1筛查 2机构建档 3学校） */
    private String sourceType;

    /** 状态（1有效 2已拆分 3已回滚） */
    private String linkStatus;

    /** 挂接时间 */
    private Date linkedAt;

    /** 解除挂接时间 */
    private Date unlinkedAt;

    /** 操作人 */
    private Long operatorId;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}