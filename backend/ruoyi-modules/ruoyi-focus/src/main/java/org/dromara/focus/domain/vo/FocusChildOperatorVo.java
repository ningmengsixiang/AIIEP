package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 儿童端当前操作人视图对象（GET /focus/child-api/me、/tasks，F6.9）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildOperatorVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 操作人用户ID */
    private Long userId;
    /** 操作人姓名（昵称优先，回退账号） */
    private String name;
    /** 当前租户编号 */
    private String tenantId;
}
