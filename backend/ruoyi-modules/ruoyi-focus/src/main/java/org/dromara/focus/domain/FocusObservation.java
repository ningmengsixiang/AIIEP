package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/**
 * 观察记录（表 focus_observation，S4 / T20 / ObservationRecord 聚合）。
 *
 * <p>教师 / 治疗师对儿童过程性文字与标签记录，可关联训练场次；来源必标（1 设备 / 2 专业观察 / 3 演示模拟），
 * 删除为软删保留痕迹。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_observation")
public class FocusObservation extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 儿童ID */
    private Long childId;

    /** 场景（1课堂 2训练 3家庭） */
    private String scene;

    /** 标签（字典 focus_obs_tag 多选，逗号分隔） */
    private String tags;

    /** 观察描述（≤2000 字） */
    private String content;

    /** 观察时间 */
    private Date obsTime;

    /** 关联训练场次业务ID（可空） */
    private String sessionId;

    /** 记录人用户ID */
    private Long recorderId;

    /** 数据来源（1设备 2专业观察 3模拟数据） */
    private String dataSource;

    /** 备注 */
    private String remark;

    /** 镜像来源类型（4家庭 5学校；非空为只读镜像） */
    private String mirrorFromType;

    /** 镜像来源记录ID */
    private Long mirrorFromId;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}