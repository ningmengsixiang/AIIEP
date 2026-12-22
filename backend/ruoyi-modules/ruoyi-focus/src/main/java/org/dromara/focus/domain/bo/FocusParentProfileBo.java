package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 家长端修改个人信息入参（PUT /api/parent/me） */
@Data
public class FocusParentProfileBo implements Serializable {
    private static final long serialVersionUID = 1L;

    @Size(max = 50, message = "姓名不能超过 50 字")
    private String name;

    /** 与儿童关系（1父 2母 3祖辈 4其他） */
    private String relation;
}