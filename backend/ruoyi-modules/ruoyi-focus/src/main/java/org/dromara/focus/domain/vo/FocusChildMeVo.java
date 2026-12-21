package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 儿童端会话信息视图对象（GET /focus/child-api/me，F6.9）
 *
 * <p>只返回操作人、租户与儿童端开关，不返回任何档案或权限菜单信息（R18）。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusChildMeVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前操作人 */
    private FocusChildOperatorVo operator;
    /** 当前租户编号 */
    private String tenantId;
    /** 当前租户名称（机构名称优先） */
    private String tenantName;
    /** 儿童端开关（focus.child.enabled 且非平台母版租户） */
    private Boolean childEnabled;
    /** 空闲自动退出分钟数（SDD：10 分钟） */
    private Integer idleLogoutMinutes;
}
