package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 家庭观察记录聚合根（表 focus_family_observation，F17.5 / T33）。
 *
 * <p>状态：1 已提交 / 2 已复核 / 3 已退回；原文本模块保留，提交时镜像一条
 * focus_observation（mirror_from_type=4 家庭，data_source=4，只读，不进评估分）。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_family_observation")
public class FocusFamilyObservation extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;

    private Long childId;

    private Long guardianId;

    /** 场景（1 家庭 / 2 外出） */
    private String scene;

    /** 行为标签编码 JSON 数组（1注意力 2情绪 3配合度 4主动沟通 5运动表现 6其他） */
    private String behaviorTagsJson;

    private String freqOrDuration;

    private String contextDesc;

    private String photoFileIdsJson;

    /** 状态（1已提交 2已复核 3已退回） */
    private String status;

    private Long reviewerId;

    private String reviewComment;

    /** 镜像 observation.id */
    private Long mirrorObservationId;

    /** 数据来源（focus_data_source_2：6 家庭） */
    private String dataSource;

    @TableLogic
    private String delFlag;
}
