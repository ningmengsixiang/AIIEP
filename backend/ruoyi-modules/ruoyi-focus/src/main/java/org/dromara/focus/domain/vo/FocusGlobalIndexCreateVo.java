package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 新建主索引结果：返回 GL 编号与疑似重复候选（不自动合并）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexCreateVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String globalNo;

    /** 是否存在疑似重复候选（0否 1是） */
    private String duplicateCandidateFlag;

    /** 疑似重复候选（脱敏，仅提示） */
    private List<FocusGlobalIndexCandidateVo> duplicateCandidates = new ArrayList<>();
}