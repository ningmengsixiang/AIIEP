package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 批量重置密码请求体
 *
 * @author ruoyi
 */
@Data
public class SysUserBatchPwdBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户ID串
     */
    private Long[] userIds;

    /**
     * 统一的新密码
     */
    private String password;

}
