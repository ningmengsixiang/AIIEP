package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 儿童负责关系成员项（PUT /focus/child/members）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildMemberBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    @NotNull(message = "成员用户ID不能为空")
    private Long userId;

    /** 成员角色（1教师 2治疗师 3医师 4其他） */
    @NotBlank(message = "成员角色不能为空")
    private String memberRole;

    /** 是否主责（0否 1是） */
    private String isPrimary;

    /** 备注 */
    @Size(max = 200, message = "成员备注不能超过 200 字")
    private String remark;
}