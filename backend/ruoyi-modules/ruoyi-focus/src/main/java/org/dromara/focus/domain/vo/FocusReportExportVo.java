package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 阶段报告导出结果 VO（F8.3 / F8.4 / T22）。
 *
 * @author aiep-focus
 */
@Data
public class FocusReportExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 导出模式：standard 标准版 / parent 家长版 */
    private String mode;
    /** 导出模式名称 */
    private String modeLabel;
    /** OSS 对象 ID */
    private Long ossId;
    /** 下载文件名 */
    private String fileName;
    /** 预签名下载链接（15 分钟有效） */
    private String url;
    /** 链接有效期（秒） */
    private Integer expireSeconds;
    /** 水印文本（机构 + 导出时间 + 操作人 + 版本 + AI-IEP） */
    private String watermark;
    /** 本次导出后的累计导出次数 */
    private Integer exportCount;
    /** 导出时间 */
    private Date exportedAt;
}