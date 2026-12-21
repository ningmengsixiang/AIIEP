package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 评估报告导出结果（GET /focus/assessment/{id}/report/export，F3.7）。
 *
 * @author aiep-focus
 */
@Data
public class FocusAssessmentExportVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** OSS 对象 ID */
    private Long ossId;
    /** 下载文件名 */
    private String fileName;
    /** 预签名下载链接（15 分钟有效） */
    private String url;
    /** 链接有效期（秒） */
    private Integer expireSeconds;
    /** 水印文本（机构名 + 操作人 + 日期 + AI-IEP） */
    private String watermark;
    private Date exportedAt;
}
