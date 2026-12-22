package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.encrypt.annotation.EncryptField;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.util.Date;

/**
 * 家长账号（表 focus_family_guardian，平台级 tenant=000000，tenant.excludes）
 *
 * <p>手机号以加密列存储、HMAC-SHA256 哈希列唯一匹配；账号独立于机构用户体系，
 * 状态 1 正常 / 2 已注销。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_family_guardian")
public class FocusFamilyGuardian extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId("id")
    private Long id;

    /** 租户编号（固定 000000） */
    private String tenantId;

    /** 手机号（加密，内存明文） */
    @EncryptField
    private String phoneEnc;

    /** 手机号哈希（匹配键，HMAC-SHA256） */
    private String phoneHash;

    /** 姓名 */
    private String name;

    /** 与儿童关系（1父 2母 3祖辈 4其他） */
    private String relation;

    /** 状态（1正常 2已注销） */
    private String status;

    /** 隐私政策同意时间 */
    private Date privacyAgreedAt;

    /** 最近登录时间 */
    private Date lastLoginAt;

    /** 通知偏好 JSON */
    private String notifyPrefJson;

    /** 来源（focus_data_source_2，家长端默认 6 家庭） */
    private String dataSource;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}