package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 离线训练场次补传入参项（POST /focus/child-api/session/sync，DDD UC-20 / R14）。
 *
 * @author aiep-focus
 */
@Data
public class FocusChildOfflineSessionBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 场次业务唯一ID（幂等键） */
    @NotBlank(message = "场次ID不能为空")
    @Size(max = 64, message = "场次ID不能超过 64 字符")
    @Pattern(regexp = "^[A-Za-z0-9._:-]+$", message = "场次ID只能包含字母、数字、点、下划线、冒号和短横线")
    private String sessionId;

    /** 儿童ID */
    @NotNull(message = "儿童ID不能为空")
    private Long childId;

    /** 训练计划项ID */
    @NotNull(message = "训练计划项ID不能为空")
    private Long planItemId;

    /** 目标ID（离线快照，可选；缺省取训练计划项当前目标） */
    private Long goalId;

    /** 关卡ID（离线快照，可选；缺省取训练计划项当前关卡） */
    private Long levelId;

    /** 开始时间（yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd HH:mm） */
    @NotBlank(message = "开始时间不能为空")
    @Size(max = 30, message = "开始时间格式不合法")
    private String startTime;

    /** 结束时间（不得早于开始时间） */
    @NotBlank(message = "结束时间不能为空")
    @Size(max = 30, message = "结束时间格式不合法")
    private String endTime;

    /** 场次状态（离线场次只允许 1完成 / 2中止） */
    @NotBlank(message = "场次状态不能为空")
    @Pattern(regexp = "^[12]$", message = "离线场次状态仅支持 1完成 / 2中止")
    private String status;

    /** 来源（1设备采集 2治疗师旁记；缺省 1） */
    @Pattern(regexp = "^[12]$", message = "场次来源不合法（1设备采集 / 2治疗师旁记）")
    private String source;

    /** 数据来源（1设备采集 2专业观察 3模拟数据；缺省 1，生产禁用 3） */
    @Pattern(regexp = "^[123]$", message = "数据来源不合法（1设备采集 / 2专业观察 / 3模拟数据）")
    private String dataSource;

    /** 设备标识 */
    @Size(max = 64, message = "设备标识不能超过 64 字符")
    private String deviceId;

    /** 是否离线场次（客户端可传 1，服务端统一记为 1） */
    private String offlineFlag;

    /** 训练指标 */
    private Map<String, Object> metrics;

    /** 中止原因（status=2 时必填） */
    @Size(max = 200, message = "中止原因不能超过 200 字")
    private String abortReason;

    /** 备注 */
    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}