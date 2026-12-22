package org.dromara.focus.domain.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 全域主索引列表查询入参（GET /focus/platform/global-index/list）
 *
 * @author aiep-focus
 */
@Data
public class FocusGlobalIndexBo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 姓名（精确匹配，服务端走 name_hash） */
    @Size(max = 50, message = "姓名不能超过 50 字")
    private String name;

    /** 手机号后四位 */
    @Size(max = 4, message = "手机号后四位不能超过 4 位")
    private String phoneTail4;

    /** GL 编号（支持模糊） */
    @Size(max = 24, message = "主索引编号不能超过 24 位")
    private String globalNo;

    /** 状态（1正常 2已合并 3已停用） */
    private String status;

    /** 行政区划码 */
    @Size(max = 20, message = "区域码不能超过 20 位")
    private String regionCode;
}