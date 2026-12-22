package org.dromara.focus.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 离线训练场次批量补传入参（POST /focus/child-api/session/sync，DDD UC-20 / R14）。
 *
 * @author aiep-focus
 */
@Data
public class FocusChildSessionSyncBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 离线场次列表（单次最多 50 条；按 session_id 逐条幂等） */
    @Valid
    @NotEmpty(message = "补传场次不能为空")
    @Size(max = 50, message = "单次最多补传 50 条场次")
    private List<FocusChildOfflineSessionBo> sessions;
}