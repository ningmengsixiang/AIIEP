package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 批量追加用户角色请求体
 *
 * @author ruoyi
 */
@Data
public class SysUserBatchRoleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户ID串
     */
    private Long[] userIds;

    /**
     * 角色ID串
     */
    private Long[] roleIds;

}
