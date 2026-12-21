package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 儿童端任务首页视图对象（GET /focus/child-api/tasks，F6.9 / R18）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildTasksVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前操作人 */
    private FocusChildOperatorVo operator;
    /** 待开始任务（仅当前操作人负责儿童，且已安排、同意有效） */
    private List<FocusChildTaskVo> tasks = new ArrayList<>();
}
