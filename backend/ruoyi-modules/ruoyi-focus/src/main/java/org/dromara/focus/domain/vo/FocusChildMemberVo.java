package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 儿童负责关系成员视图对象
 *
 * @author aiep-focus
 */
@Data
public class FocusChildMemberVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private String userName;
    private String memberRole;
    private String isPrimary;
    private String remark;
}
