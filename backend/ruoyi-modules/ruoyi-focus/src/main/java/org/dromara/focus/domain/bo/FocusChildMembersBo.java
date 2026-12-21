package org.dromara.focus.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 保存儿童主责与团队成员入参（PUT /focus/child/members，R01 / 40011）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildMembersBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 儿童ID */
    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 个案团队成员（至少 1 名主责） */
    @Valid
    @NotEmpty(message = "团队成员不能为空")
    private List<FocusChildMemberBo> members;
}