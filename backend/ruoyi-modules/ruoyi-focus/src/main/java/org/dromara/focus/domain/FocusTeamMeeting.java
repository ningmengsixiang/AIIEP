package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/**
 * 团队会议（表 focus_team_meeting，F4.5 / UC-16）
 *
 * <p>绑定计划与计划版本快照；归档前可补充纪要 / 决议 / 附件，归档后只读。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_team_meeting")
public class FocusTeamMeeting extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 会议编号（MT-yymm-0001） */
    private String meetingNo;

    /** 绑定计划ID */
    private Long planId;

    /** 计划版本快照 */
    private Integer planVersion;

    /** 儿童ID */
    private Long childId;

    /** 会议时间 */
    private Date meetingTime;

    /** 地点 */
    private String place;

    /** 主持人用户ID */
    private Long hostUserId;

    /** 参会人 JSON 数组：[{name, role, attended}] */
    private String attendeesJson;

    /** 监护人是否参加（0否 1是） */
    private String guardianAttended;

    /** 会议纪要 */
    private String minutes;

    /** 会议决议 */
    private String decision;

    /** 附件ID列表（逗号分隔） */
    private String attachmentIds;

    /** 状态（1待补充纪要 2已归档） */
    private String status;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}