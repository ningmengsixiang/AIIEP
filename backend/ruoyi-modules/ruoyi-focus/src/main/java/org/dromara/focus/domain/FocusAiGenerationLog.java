package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.util.Date;

/**
 * AI 使用留痕（表 focus_ai_generation_log，F13.4 / T23）。
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_ai_generation_log")
public class FocusAiGenerationLog extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 使用人用户ID */
    private Long userId;

    /** 场景（1 计划建议 2 报告解读 3 政策问答） */
    private String scene;

    /** 输入摘要（脱敏，≤500 字） */
    private String inputDigest;

    /** 输出 JSON */
    private String outputJson;

    /** 模型版本 */
    private String modelVersion;

    /** 是否采纳（0否 1是） */
    private String adopted;

    /** 采纳时间 */
    private Date adoptedTime;
}