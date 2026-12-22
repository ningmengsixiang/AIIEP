package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 家长-儿童绑定（表 focus_family_binding，平台级 tenant=儿童所属机构，tenant.excludes）
 *
 * <p>同家长同儿童仅 1 条有效绑定；同儿童仅 1 名主监护人；
 * 状态 1 已绑定 / 2 已解绑。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_family_binding")
public class FocusFamilyBinding extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;

    /** 租户编号（儿童所属机构） */
    private String tenantId;

    /** 家长账号ID */
    private Long guardianId;

    /** 儿童ID */
    private Long childId;

    /** 绑定来源（1邀请码 2二维码 3治疗师派发） */
    private String bindSource;

    /** 是否主监护人（0否 1是） */
    private String isPrimary;

    /** 状态（1已绑定 2已解绑） */
    private String status;

    /** 绑定时间 */
    private Date bindAt;

    /** 解绑时间 */
    private Date unbindAt;

    /** 解绑原因 */
    private String unbindReason;

    /** 权限集合 JSON（打卡/观察/留言/预约/签字/授权/隐私） */
    private String permissionsJson;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}