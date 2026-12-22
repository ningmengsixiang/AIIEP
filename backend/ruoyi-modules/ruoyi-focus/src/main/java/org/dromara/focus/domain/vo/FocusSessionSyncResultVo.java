package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 离线场次补传结果项（POST /focus/child-api/session/sync，DDD UC-20 / R14）。
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionSyncResultVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 场次业务唯一ID */
    private String sessionId;
    /** 结果（created 新建 / duplicated 已存在忽略，均视为成功） */
    private String result;
    /** 场次主键ID */
    private Long id;
    /** 场次状态（以已存在记录 / 新记录为准） */
    private String status;
}