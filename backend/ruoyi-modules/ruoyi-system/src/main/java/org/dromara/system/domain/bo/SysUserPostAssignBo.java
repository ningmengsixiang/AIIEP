package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 批量追加用户岗位请求体
 *
 * @author ruoyi
 */
@Data
public class SysUserPostAssignBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 目标岗位ID
     */
    private Long postId;

    /**
     * 用户ID串
     */
    private Long[] userIds;

}
