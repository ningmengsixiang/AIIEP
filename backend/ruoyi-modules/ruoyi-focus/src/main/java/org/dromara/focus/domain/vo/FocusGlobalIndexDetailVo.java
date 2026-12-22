package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 主索引详情（脱敏 Key 信息 + 挂接档案 + 疑似重复候选 + 合并快照线索）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String globalNo;

    /** 姓名（脱敏） */
    private String nameMask;

    /** 手机号后四位 */
    private String phoneTail4;

    private LocalDate birthDate;

    private String regionCode;

    /** 状态（1正常 2已合并 3已停用） */
    private String status;

    private String duplicateCandidateFlag;

    private Long mergedIntoId;

    private String mergedIntoNo;

    private Date mergedAt;

    /** 解析历史（仅在状态=2 时返回） */
    private Long mergeAuditId;

    private String guardianNameMask;

    private String guardianIdTail4;

    private String remark;

    /** 有效挂接数 */
    private Integer linkCount;

    private Date createTime;

    private Date updateTime;

    /** 挂接档案（含历史拆分 / 回滚记录） */
    private List<FocusGlobalIndexLinkVo> links = new ArrayList<>();

    /** 疑似重复候选（脱敏，排除自身） */
    private List<FocusGlobalIndexCandidateVo> duplicateCandidates = new ArrayList<>();
}