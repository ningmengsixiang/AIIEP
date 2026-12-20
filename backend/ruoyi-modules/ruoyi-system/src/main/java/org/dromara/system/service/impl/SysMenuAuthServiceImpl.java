package org.dromara.system.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.system.domain.SysRoleMenu;
import org.dromara.system.domain.vo.MenuAuthUserVo;
import org.dromara.system.mapper.SysMenuMapper;
import org.dromara.system.mapper.SysRoleMenuMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.service.ISysMenuAuthService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 菜单授权服务实现
 *
 * @author ruoyi
 */
@Service
@RequiredArgsConstructor
public class SysMenuAuthServiceImpl implements ISysMenuAuthService {

    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserMapper userMapper;

    @Override
    public List<Long> selectCheckedRoleIds(Long menuId) {
        return roleMenuMapper.selectObjs(new LambdaQueryWrapper<SysRoleMenu>()
            .select(SysRoleMenu::getRoleId)
            .eq(SysRoleMenu::getMenuId, menuId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMenuAuthRoles(Long menuId, Long[] roleIds) {
        if (ObjectUtil.isNull(menuId)) {
            throw new ServiceException("菜单ID不能为空");
        }
        if (ObjectUtil.isNull(menuMapper.selectById(menuId))) {
            throw new ServiceException("菜单不存在");
        }
        List<Long> roleList = roleIds == null
            ? new ArrayList<>()
            : new ArrayList<>(new LinkedHashSet<>(Arrays.asList(roleIds)));
        roleList.remove(SystemConstants.SUPER_ADMIN_ID);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, menuId));
        if (!roleList.isEmpty()) {
            List<SysRoleMenu> toInsert = new ArrayList<>();
            for (Long roleId : roleList) {
                SysRoleMenu roleMenu = new SysRoleMenu();
                roleMenu.setRoleId(roleId);
                roleMenu.setMenuId(menuId);
                toInsert.add(roleMenu);
            }
            roleMenuMapper.insertBatch(toInsert);
        }
    }

    @Override
    public List<MenuAuthUserVo> selectMenuAuthUsers(Long menuId) {
        if (ObjectUtil.isNull(menuId)) {
            throw new ServiceException("菜单ID不能为空");
        }
        return userMapper.selectMenuAuthUsers(menuId);
    }

}
