package org.dromara.system.service;

import org.dromara.system.domain.vo.MenuAuthUserVo;

import java.util.List;

/**
 * 菜单授权服务
 *
 * @author ruoyi
 */
public interface ISysMenuAuthService {

    /**
     * 查询拥有指定菜单的角色ID集合
     *
     * @param menuId 菜单ID
     * @return 角色ID集合
     */
    List<Long> selectCheckedRoleIds(Long menuId);

    /**
     * 覆盖保存菜单的角色授权(超级管理员角色不落库,天然拥有全部权限)
     *
     * @param menuId  菜单ID
     * @param roleIds 角色ID串
     */
    void updateMenuAuthRoles(Long menuId, Long[] roleIds);

    /**
     * 查询拥有指定菜单权限的用户
     *
     * @param menuId 菜单ID
     * @return 用户列表
     */
    List<MenuAuthUserVo> selectMenuAuthUsers(Long menuId);

}
