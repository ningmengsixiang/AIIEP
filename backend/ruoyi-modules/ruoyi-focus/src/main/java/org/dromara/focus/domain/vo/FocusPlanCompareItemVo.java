package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 版本差异目标 / 服务项（changeType：added / removed / changed / unchanged）
 *
 * @author aiep-focus
 */
@Data
public class FocusPlanCompareItemVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String changeType;
    private String itemKey;
    private String title;
    private String summary;
    private List<FocusPlanCompareFieldVo> changes = new ArrayList<>();
}