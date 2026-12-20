package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 批量调整用户部门请求体
 *
 * @author ruoyi
 */
@Data
public class SysUserDeptAssignBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 目标部门ID
     */
    private Long deptId;

    /**
     * 用户ID串
     */
    private Long[] userIds;

}
