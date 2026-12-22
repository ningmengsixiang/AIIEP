package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 家庭任务点评 / 追加留言（表 focus_home_task_comment，F17.4 / T32）。
 *
 * <p>治疗师点评 author_id 为正数机构用户ID；家长追加留言 author_id 存负数 guardianId 以区分。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_home_task_comment")
public class FocusHomeTaskComment extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;

    private Long taskId;

    private Long checkinId;

    private Long authorId;

    private String content;

    private Long voiceFileId;

    @TableLogic
    private String delFlag;
}
