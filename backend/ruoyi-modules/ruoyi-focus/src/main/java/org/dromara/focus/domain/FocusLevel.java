package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 关卡库（表 focus_level）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_level")
public class FocusLevel extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 关卡编码 */
    private String levelCode;

    /** 关卡名称 */
    private String levelName;

    /** 目标维度（逗号分隔） */
    private String dimensions;

    /** 难度（1 L1 2 L2 3 L3） */
    private String difficulty;

    /** 玩法说明 */
    private String playDesc;

    /** 建议时长（秒） */
    private Integer durationSec;

    /** 适用年龄 */
    private String ageRange;

    /** 素材版本 */
    private String assetVersion;

    /** 形态（2d_touch / eye / tablet） */
    private String gameType;

    /** 状态（1上架 0下架） */
    private String status;

    /** 排序 */
    private Integer sortOrder;

    /** 备注 */
    private String remark;

    /** 删除标志 */
    @TableLogic
    private String delFlag;
}
