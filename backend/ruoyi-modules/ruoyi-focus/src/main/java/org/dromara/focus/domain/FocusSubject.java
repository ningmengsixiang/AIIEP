package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 训练科目库（表 focus_subject）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_subject")
public class FocusSubject extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /** 科目编码 */
    private String subjectCode;

    /** 科目名称 */
    private String subjectName;

    /** 能力分类：注意 / 记忆 / 感知 / 执行 / 社交 */
    private String category;

    /** 关联训练维度（逗号分隔） */
    private String dimensionCodes;

    /** 适用年龄 */
    private String ageRange;

    /** 科目说明 */
    private String description;

    /** 状态（1启用 0停用） */
    private String status;

    /** 排序 */
    private Integer sortOrder;

    @TableLogic
    private String delFlag;
}
