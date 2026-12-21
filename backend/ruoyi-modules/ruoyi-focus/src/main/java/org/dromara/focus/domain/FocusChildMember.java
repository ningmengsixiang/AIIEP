package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 儿童负责关系（个案团队）（表 focus_child_member）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_child_member")
public class FocusChildMember extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 儿童ID */
    private Long childId;

    /** 用户ID */
    private Long userId;

    /** 成员角色（1教师 2治疗师 3医师 4其他） */
    private String memberRole;

    /** 是否主责（0否 1是） */
    private String isPrimary;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}