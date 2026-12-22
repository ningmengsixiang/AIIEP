package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/**
 * 家庭任务打卡记录（表 focus_home_task_checkin，F17.2 / T32）。
 *
 * <p>completion：1 完成 / 2 部分完成 / 3 未完成；is_late / late_flag 标记超期 48 小时内补卡。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_home_task_checkin")
public class FocusHomeTaskCheckin extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;

    private Long taskId;

    private Long guardianId;

    private String contentText;

    /** 图片 / 视频文件ID数组 JSON */
    private String mediaIdsJson;

    private Integer mediaDurationSec;

    private Date checkinAt;

    /** 是否超期打卡（0否 1是） */
    private String isLate;

    /** 补卡标记（0否 1是） */
    private String lateFlag;

    /** 完成度（1完成 2部分 3未完成） */
    private String completion;

    /** 审计备注（含照片/视频用途告知留痕） */
    private String auditRemark;

    @TableLogic
    private String delFlag;
}
