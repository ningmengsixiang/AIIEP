package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 角色菜单权限请求体
 *
 * @author ruoyi
 */
@Data
public class SysRoleMenuBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 角色ID
     */
    private Long roleId;

    /**
     * 菜单ID串
     */
    private Long[] menuIds;

}
