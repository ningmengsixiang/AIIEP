package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDate;
import java.util.Date;
/**
 * 机构资料（1 租户 1 行）（表 focus_org_profile）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_org_profile")
public class FocusOrgProfile extends TenantEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 机构名称 */
    private String orgName;

    /** 机构类型（1特教学校 2定点康复机构 3康复医院 4康复医疗中心 5其他） */
    private String orgType;

    /** 定点等级（0非定点 1一级 2二级 3三级） */
    private String levelCode;

    /** 执业/办学许可证号 */
    private String licenseNo;

    /** 定点协议编号 */
    private String agreementNo;

    /** 协议开始日期 */
    private LocalDate agreementStart;

    /** 协议结束日期 */
    private LocalDate agreementEnd;

    /** 负责人 */
    private String legalPerson;

    /** 联系人 */
    private String contactName;

    /** 联系电话 */
    private String contactPhone;

    /** 地址 */
    private String address;

    /** 简介 */
    private String intro;

    /** 初始化状态（0未初始化 1已初始化 2失败） */
    private String initStatus;

    /** 初始化时间 */
    private Date initTime;

    /** 初始化结果说明 */
    private String initMsg;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}
