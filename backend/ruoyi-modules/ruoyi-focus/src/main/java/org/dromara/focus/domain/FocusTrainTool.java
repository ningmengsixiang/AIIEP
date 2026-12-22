package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 训练工具库（表 focus_train_tool）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_train_tool")
public class FocusTrainTool extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 工具编码（与关卡 game_type 对应） */
    private String toolCode;

    /** 工具名称 */
    private String toolName;

    /** 所属科目编码 */
    private String subjectCode;

    /** 玩法说明 */
    private String playGuide;

    /** 训练目标提示 */
    private String trainHint;

    /** 状态（1启用 0停用） */
    private String status;

    /** 排序 */
    private Integer sortOrder;

    @TableLogic
    private String delFlag;
}
