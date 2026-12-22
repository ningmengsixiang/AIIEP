package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;

/**
 * 家庭训练任务聚合根（表 focus_home_task，F17.2 / T32）。
 *
 * <p>状态：0 待打卡 / 1 待点评 / 2 已点评 / 3 已过期 / 4 已关闭；
 * 来源 source_type：1 治疗师或医师 / 2 学校教师简版；data_source 固定 6（家庭）。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_home_task")
public class FocusHomeTask extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;

    /** 任务编号 HT-YYMM-0001 */
    private String taskNo;

    private Long childId;

    private Long iepPlanId;

    private Long goalId;

    private Long issuerId;

    /** 来源（1治疗师/医师 2学校教师简版） */
    private String sourceType;

    private String title;

    private String description;

    /** 示范图文/短视频文件ID数组 JSON */
    private String mediaIdsJson;

    private String frequency;

    private Integer suggestDurationMin;

    private LocalDate dueDate;

    private String checkinRequire;

    /** 状态（0待打卡 1待点评 2已点评 3已过期 4已关闭） */
    private String status;

    private String batchId;

    private Long templateId;

    /** 数据来源（focus_data_source_2：6家庭） */
    private String dataSource;

    @TableLogic
    private String delFlag;
}
