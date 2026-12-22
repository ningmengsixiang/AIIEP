package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 训练场次开始入参（管理端 POST /focus/session/start，儿童端 POST /focus/child-api/session/start）。
 *
 * <p>管理端 {@code sessionId} 可为空（服务端生成 UUID），{@code source} 缺省为治疗师旁记（2）；
 * 儿童端必须提供 {@code sessionId}，来源固定设备采集（1），并严格校验当前操作人负责关系。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusSessionStartBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 场次业务唯一ID（建议 UUID；租户内唯一，同 ID 重复开始幂等返回已有场次） */
    @Size(max = 64, message = "场次ID不能超过 64 字符")
    @Pattern(regexp = "^[A-Za-z0-9._:-]*$", message = "场次ID只能包含字母、数字、点、下划线、冒号和短横线")
    private String sessionId;

    /** 训练计划项ID */
    @NotNull(message = "训练计划项不能为空")
    private Long planItemId;

    /** 儿童ID（可选；提供时必须与训练计划项所属儿童一致） */
    private Long childId;

    /** 来源（1设备采集 2治疗师旁记；管理端缺省 2，儿童端固定 1） */
    @Pattern(regexp = "^[12]$", message = "场次来源不合法（1设备采集 / 2治疗师旁记）")
    private String source;

    /** 设备标识 */
    @Size(max = 64, message = "设备标识不能超过 64 字符")
    private String deviceId;

    /** 备注 */
    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}