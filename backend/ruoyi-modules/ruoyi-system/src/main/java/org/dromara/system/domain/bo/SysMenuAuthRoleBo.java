package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 菜单分配角色请求体
 *
 * @author ruoyi
 */
@Data
public class SysMenuAuthRoleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 菜单ID
     */
    private Long menuId;

    /**
     * 拥有该菜单的角色ID串
     */
    private Long[] roleIds;

}
