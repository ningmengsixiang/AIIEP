package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 档案包导出结果（POST /focus/child/export/{id}）
 *
 * @author aiep-focus
 */
@Data
public class FocusChildExportVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** OSS 对象 ID */
    private Long ossId;

    /** 下载文件名 */
    private String fileName;

    /** 预签名下载链接（15 分钟有效） */
    private String url;

    /** 链接有效期（秒） */
    private Integer expireSeconds;

    /** 水印文本（机构名 + 导出时间 + 操作人 + AI-IEP） */
    private String watermark;

    private Date exportedAt;
}
