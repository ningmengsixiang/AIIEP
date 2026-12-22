package org.dromara.focus.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.encrypt.annotation.EncryptField;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDate;
import java.util.Date;

/**
 * 全域儿童主索引（表 focus_child_global_index，平台级，tenant.excludes）
 *
 * <p>只维护平台级挂接关系，不存儿童完整业务档案；敏感姓名与手机号通过
 * {@link EncryptField} 加密，匹配使用 HMAC-SHA256 哈希列，出参一律脱敏。</p>
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("focus_child_global_index")
public class FocusChildGlobalIndex extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id")
    private Long id;

    /** 租户编号（固定000000，平台级） */
    private String tenantId;

    /** 主索引编号（GL-YYYY-######） */
    private String globalNo;

    /** 姓名（加密，内存明文） */
    @EncryptField
    private String nameEnc;

    /** 姓名哈希（匹配键，HMAC-SHA256） */
    private String nameHash;

    /** 监护人手机号哈希（匹配键，HMAC-SHA256） */
    private String phoneHash;

    /** 监护人手机号（加密，内存明文） */
    @EncryptField
    private String guardianPhoneEnc;

    /** 监护人姓名（仅用于辅助键人工复核） */
    private String guardianName;

    /** 监护人证件尾号4位 */
    private String guardianIdTail4;

    /** 出生日期 */
    private LocalDate birthDate;

    /** 行政区划码 */
    private String regionCode;

    /** 状态（1正常 2已合并 3已停用） */
    private String status;

    /** 是否存在疑似重复候选（0否 1是，只提示不自动合并） */
    private String duplicateCandidateFlag;

    /** 合并入主索引ID */
    private Long mergedIntoId;

    /** 合并时间 */
    private Date mergedAt;

    /** 备注 */
    private String remark;

    /** 删除标志（0存在 1删除） */
    @TableLogic
    private String delFlag;
}