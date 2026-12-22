package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 居家干预指导库聚合根（表 focus_guidance_content，F17.3 / T33）。
 *
 * <p>状态：0 草稿 / 1 待审 / 2 已上架 / 3 已下架；仅已上架家长端可见；
 * 审核人不能是作者；AI 生成内容 ai_flag=1 必须人工审核通过后才可上架。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_guidance_content")
public class FocusGuidanceContent extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Long id;

    /** 内容编号 GL-YYYY-###### */
    private String contentNo;

    private String title;

    /** 维度（专注 / 情绪 / 社交 / 语言 / 生活自理） */
    private String dimension;

    private Integer ageMin;

    private Integer ageMax;

    /** 场景标签 JSON 数组（家庭 / 外出） */
    private String sceneTagsJson;

    /** 内容类型（1 图文 / 2 短视频） */
    private String contentType;

    /** 媒体文件 ID JSON 数组 */
    private String mediaIdsJson;

    private String body;

    /** 状态（0草稿 1待审 2已上架 3已下架） */
    private String status;

    private Long authorId;

    private Long reviewerId;

    private Integer viewCount;

    /** 是否 AI 生成（0否 1是） */
    @TableField("is_ai_generated")
    private String isAiGenerated;

    /** AI 标识（0否 1是） */
    private String aiFlag;

    @TableLogic
    private String delFlag;
}
