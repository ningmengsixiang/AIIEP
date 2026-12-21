package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 儿童档案敏感字段明文（GET /focus/child/{id}/sensitive，写审计 action=view_field）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildSensitiveVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String certNo;
    private String guardianName;
    private String guardianPhone;
}
