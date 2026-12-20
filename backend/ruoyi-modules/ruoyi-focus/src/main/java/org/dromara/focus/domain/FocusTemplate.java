package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 模板配置（表 focus_template）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_template")
public class FocusTemplate extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 模板类型（1 IEP 2 报告 3 评估表 4 同意书 5 家长版报告） */
    private String tplType;

    /** 模板名称 */
    private String tplName;

    /** 版本 */
    private String version;

    /** 模板内容 JSON */
    private String contentJson;

    /** 锁定字段 */
    private String lockedFields;

    /** 状态（0正常 1停用） */
    private String status;

    /** 删除标志 */
    @TableLogic
    private String delFlag;
}
