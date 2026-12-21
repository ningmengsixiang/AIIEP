package org.dromara.focus.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 档案完整性检查结果（缺项列表，F2.5 / F9.4）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildArchiveCheckVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否通过（无缺项） */
    private boolean passed;

    /** 缺项列表（空表示全部齐备） */
    private List<MissingItem> missing = new ArrayList<>();

    /** 已齐备项 */
    private List<MissingItem> done = new ArrayList<>();

    private Date checkedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MissingItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private String code;
        private String label;
        private String hint;
    }
}
