package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusReportDraftBo;
import org.dromara.focus.domain.bo.FocusReportGenerateBo;
import org.dromara.focus.domain.bo.FocusReportInvalidateBo;
import org.dromara.focus.domain.bo.FocusReportSignBo;
import org.dromara.focus.domain.vo.FocusReportExportVo;
import org.dromara.focus.domain.vo.FocusReportTrendVo;
import org.dromara.focus.domain.vo.FocusReportVo;

/**
 * 阶段报告服务接口（F8.1 / F8.2 / T21）。
 *
 * @author aiep-focus
 */
public interface IFocusReportService {

    TableDataInfo<FocusReportVo> queryPageList(Long childId, String status, String reportType,
                                               String keyword, PageQuery pageQuery);

    FocusReportVo queryDetail(Long id);

    FocusReportVo generate(FocusReportGenerateBo bo);

    FocusReportVo updateDraft(FocusReportDraftBo bo);

    FocusReportVo submit(Long id);

    FocusReportVo sign(Long id, FocusReportSignBo bo);

    FocusReportVo invalidate(Long id, FocusReportInvalidateBo bo);

    /** 导出报告 PDF（standard 标准版 / parent 家长版，含水印与合规声明） */
    FocusReportExportVo exportReport(Long id, String mode);

    /** 查询儿童历史报告趋势（仅已签发报告，按周期升序） */
    FocusReportTrendVo queryTrend(Long childId);
}