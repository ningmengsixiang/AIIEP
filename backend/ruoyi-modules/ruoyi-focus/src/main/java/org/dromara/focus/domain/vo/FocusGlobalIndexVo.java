package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 全域主索引列表行（脱敏：姓名掩码 + 手机号后四位）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /** GL 编号 */
    private String globalNo;

    /** 姓名（脱敏） */
    private String nameMask;

    /** 手机号后四位 */
    private String phoneTail4;

    private LocalDate birthDate;

    private String regionCode;

    /** 状态（1正常 2已合并 3已停用） */
    private String status;

    /** 是否存在疑似重复候选（0否 1是） */
    private String duplicateCandidateFlag;

    /** 合并入主索引ID */
    private Long mergedIntoId;

    /** 合并入主索引编号 */
    private String mergedIntoNo;

    /** 合并时间 */
    private Date mergedAt;

    /** 有效挂接数 */
    private Integer linkCount;

    private String remark;

    private Date createTime;

    private Date updateTime;
}