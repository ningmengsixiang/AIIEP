package org.dromara.flowable.service;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.flowable.common.FlowTenantHelper;
import org.dromara.system.domain.bo.SysRoleBo;
import org.dromara.system.domain.bo.SysUserBo;
import org.dromara.system.domain.vo.SysRoleVo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.service.ISysRoleService;
import org.dromara.system.service.ISysUserService;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 流程审批人动态解析(BPMN 表达式调用, 请求线程求值, 租户上下文存在)
 * <p>
 * flowable:assignee="${flowAssignee.firstUserOfRole('deptLeader')}"
 * flowable:candidateUsers="${flowAssignee.candidateUsersOfRole('deptLeader')}"
 * flowable:candidateGroups="${flowAssignee.candidateGroupsOfRole('deptLeader')}"
 * 返回身份一律为 userId 字符串(雪花全局唯一), 候选组带租户前缀
 */
@Component("flowAssignee")
@RequiredArgsConstructor
public class FlowAssigneeService {

    private final ISysRoleService roleService;
    private final ISysUserService userService;

    public String firstUserOfRole(String roleKey) {
        List<String> users = usersOfRole(roleKey);
        return users.isEmpty() ? null : users.get(0);
    }

    public String candidateUsersOfRole(String roleKey) {
        return String.join(",", usersOfRole(roleKey));
    }

    public String candidateGroupsOfRole(String roleKey) {
        return FlowTenantHelper.group(roleKey);
    }

    /** 角色下正常用户的 userId 列表(BPMN 会签多实例集合表达式) */
    public List<String> usersOfRoleList(String roleKey) {
        return usersOfRole(roleKey);
    }

    /** 当前登录人的候选组(租户前缀 + 角色标识) */
    public List<String> currentGroups() {
        return roleService.selectRolePermissionByUserId(LoginHelper.getUserId()).stream()
            .map(FlowTenantHelper::group)
            .toList();
    }

    private List<String> usersOfRole(String roleKey) {
        if (StringUtils.isEmpty(roleKey)) {
            return List.of();
        }
        SysRoleBo roleBo = new SysRoleBo();
        roleBo.setRoleKey(roleKey);
        roleBo.setStatus("0");
        SysRoleVo role = roleService.selectRoleList(roleBo).stream()
            .filter(r -> roleKey.equals(r.getRoleKey()))
            .findFirst()
            .orElse(null);
        if (role == null) {
            return List.of();
        }
        SysUserBo userBo = new SysUserBo();
        userBo.setRoleId(role.getRoleId());
        userBo.setStatus("0");
        // 审批人解析不受当前登录人数据权限(部门范围)限制
        return DataPermissionHelper.ignore(() -> userService.selectAllocatedList(userBo, new PageQuery(Integer.MAX_VALUE, 1)))
            .getRows().stream()
            .map(SysUserVo::getUserId)
            .map(String::valueOf)
            .toList();
    }
}