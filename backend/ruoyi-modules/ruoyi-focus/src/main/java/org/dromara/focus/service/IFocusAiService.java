package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusAiLogBo;
import org.dromara.focus.domain.bo.FocusAiPlanSuggestBo;
import org.dromara.focus.domain.bo.FocusAiQaBo;
import org.dromara.focus.domain.bo.FocusAiReportSuggestBo;
import org.dromara.focus.domain.vo.FocusAiConfigVo;
import org.dromara.focus.domain.vo.FocusAiLogVo;
import org.dromara.focus.domain.vo.FocusAiPlanSuggestVo;
import org.dromara.focus.domain.vo.FocusAiQaVo;
import org.dromara.focus.domain.vo.FocusAiReportSuggestVo;

/**
 * AI 辅助与使用留痕服务（F13.1–F13.5 / AC-16 / T23）。
 *
 * @author aiep-focus
 */
public interface IFocusAiService {

    FocusAiConfigVo config();

    FocusAiPlanSuggestVo planSuggest(FocusAiPlanSuggestBo bo);

    FocusAiReportSuggestVo reportSuggest(FocusAiReportSuggestBo bo);

    FocusAiQaVo qa(FocusAiQaBo bo);

    TableDataInfo<FocusAiLogVo> queryLogPageList(FocusAiLogBo bo, PageQuery pageQuery);

    FocusAiLogVo queryLogById(Long id);

    FocusAiLogVo adopt(Long id);
}