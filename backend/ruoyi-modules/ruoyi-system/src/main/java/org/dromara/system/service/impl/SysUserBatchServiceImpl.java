package org.dromara.system.service.impl;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.SysUserPost;
import org.dromara.system.domain.SysUserRole;
import org.dromara.system.mapper.SysPostMapper;
import org.dromara.system.mapper.SysRoleMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.mapper.SysUserPostMapper;
import org.dromara.system.mapper.SysUserRoleMapper;
import org.dromara.system.service.ISysUserBatchService;
import org.dromara.system.service.ISysUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户批量操作服务实现
 *
 * @author ruoyi
 */
@Service
@RequiredArgsConstructor
public class SysUserBatchServiceImpl implements ISysUserBatchService {

    private final ISysUserService userService;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserPostMapper userPostMapper;
    private final SysRoleMapper roleMapper;
    private final SysPostMapper postMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int resetPwdBatch(Long[] userIds, String password) {
        if (ArrayUtil.isEmpty(userIds)) {
            throw new ServiceException("请选择要重置密码的用户");
        }
        for (Long userId : userIds) {
            userService.checkUserAllowed(userId);
            userService.checkUserDataScope(userId);
        }
        int rows = 0;
        for (Long userId : userIds) {
            rows += userService.resetUserPwd(userId, password);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void authRoleAppend(Long[] userIds, Long[] roleIds) {
        if (ArrayUtil.isEmpty(userIds) || ArrayUtil.isEmpty(roleIds)) {
            throw new ServiceException("请选择用户和角色");
        }
        List<Long> roleList = new ArrayList<>(new LinkedHashSet<>(Arrays.asList(roleIds)));
        roleList.remove(SystemConstants.SUPER_ADMIN_ID);
        if (roleList.isEmpty()) {
            throw new ServiceException("不允许为普通用户分配超级管理员角色，请至少选择一个其他角色");
        }
        if (roleMapper.selectRoleCount(roleList) != roleList.size()) {
            throw new ServiceException("没有权限访问角色的数据");
        }
        Set<Long> idSet = new LinkedHashSet<>(Arrays.asList(userIds));
        for (Long userId : idSet) {
            userService.checkUserAllowed(userId);
            userService.checkUserDataScope(userId);
        }
        Set<String> exists = new HashSet<>();
        userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .in(SysUserRole::getUserId, idSet)
                .in(SysUserRole::getRoleId, roleList))
            .forEach(ur -> exists.add(ur.getUserId() + ":" + ur.getRoleId()));
        List<SysUserRole> toInsert = new ArrayList<>();
        for (Long userId : idSet) {
            for (Long roleId : roleList) {
                if (!exists.contains(userId + ":" + roleId)) {
                    SysUserRole userRole = new SysUserRole();
                    userRole.setUserId(userId);
                    userRole.setRoleId(roleId);
                    toInsert.add(userRole);
                }
            }
        }
        if (!toInsert.isEmpty()) {
            userRoleMapper.insertBatch(toInsert);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignDept(Long deptId, Long[] userIds) {
        if (ObjectUtil.isNull(deptId) || ArrayUtil.isEmpty(userIds)) {
            throw new ServiceException("请选择部门和用户");
        }
        Set<Long> idSet = new LinkedHashSet<>(Arrays.asList(userIds));
        for (Long userId : idSet) {
            userService.checkUserAllowed(userId);
            userService.checkUserDataScope(userId);
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
            .set(SysUser::getDeptId, deptId)
            .in(SysUser::getUserId, idSet));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignPost(Long postId, Long[] userIds) {
        if (ObjectUtil.isNull(postId) || ArrayUtil.isEmpty(userIds)) {
            throw new ServiceException("请选择岗位和用户");
        }
        if (postMapper.selectPostCount(List.of(postId)) == 0) {
            throw new ServiceException("没有权限访问岗位的数据");
        }
        Set<Long> idSet = new LinkedHashSet<>(Arrays.asList(userIds));
        for (Long userId : idSet) {
            userService.checkUserAllowed(userId);
            userService.checkUserDataScope(userId);
        }
        Set<Long> exists = new HashSet<>();
        userPostMapper.selectList(new LambdaQueryWrapper<SysUserPost>()
                .in(SysUserPost::getUserId, idSet)
                .eq(SysUserPost::getPostId, postId))
            .forEach(up -> exists.add(up.getUserId()));
        List<SysUserPost> toInsert = new ArrayList<>();
        for (Long userId : idSet) {
            if (!exists.contains(userId)) {
                SysUserPost userPost = new SysUserPost();
                userPost.setUserId(userId);
                userPost.setPostId(postId);
                toInsert.add(userPost);
            }
        }
        if (!toInsert.isEmpty()) {
            userPostMapper.insertBatch(toInsert);
        }
    }

}
