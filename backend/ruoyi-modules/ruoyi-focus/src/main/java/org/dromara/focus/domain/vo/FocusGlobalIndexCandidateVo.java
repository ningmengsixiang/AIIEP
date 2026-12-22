package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 疑似重复候选（脱敏展示，仅提示不自动合并）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexCandidateVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String globalNo;

    /** 姓名（脱敏） */
    private String nameMask;

    /** 手机号后四位 */
    private String phoneTail4;

    private LocalDate birthDate;

    private String regionCode;

    private String status;

    /** 监护人姓名（脱敏） */
    private String guardianNameMask;

    /** 监护人证件尾号4位（禁止完整证件号） */
    private String guardianIdTail4;

    /** 命中类型：MATCH_KEY 匹配键 / ASSIST_KEY 辅助键 / BOTH 两者均命中 */
    private String matchType;

    /** 命中的辅助键名称（仅人工复核参考） */
    private List<String> matchedAssistKeys = new ArrayList<>();

    private String duplicateCandidateFlag;
}