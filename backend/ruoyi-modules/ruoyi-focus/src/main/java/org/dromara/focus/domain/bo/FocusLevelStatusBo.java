package org.dromara.focus.domain.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 关卡上下架入参（PUT /focus/config/level/{id}/status）
 *
 * @author aiep-focus
 */
@Data
public class FocusLevelStatusBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态（1上架 0下架） */
    private String status;
}
