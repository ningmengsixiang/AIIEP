package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 儿童查重候选（姓名 + 出生日期 + 证件后四位，命中仅提示不硬拦）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildDuplicateVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String childNo;
    private String name;
    private LocalDate birthDate;
    private String status;
    /** 证件号（脱敏） */
    private String certNoMask;
}
