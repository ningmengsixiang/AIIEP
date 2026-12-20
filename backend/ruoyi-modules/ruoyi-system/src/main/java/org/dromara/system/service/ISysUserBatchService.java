package org.dromara.system.service;

/**
 * 用户批量操作服务
 *
 * @author ruoyi
 */
public interface ISysUserBatchService {

    /**
     * 批量重置密码
     *
     * @param userIds  用户ID串
     * @param password 新密码(已加密)
     * @return 成功条数
     */
    int resetPwdBatch(Long[] userIds, String password);

    /**
     * 批量追加用户角色(不覆盖已有角色)
     *
     * @param userIds 用户ID串
     * @param roleIds 角色ID串
     */
    void authRoleAppend(Long[] userIds, Long[] roleIds);

    /**
     * 批量调整用户部门(覆盖原部门)
     *
     * @param deptId  目标部门ID
     * @param userIds 用户ID串
     */
    void assignDept(Long deptId, Long[] userIds);

    /**
     * 批量追加用户岗位(不覆盖已有岗位)
     *
     * @param postId  目标岗位ID
     * @param userIds 用户ID串
     */
    void assignPost(Long postId, Long[] userIds);

}
