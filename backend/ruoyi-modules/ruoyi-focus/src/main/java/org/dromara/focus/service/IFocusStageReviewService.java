package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusStageReviewAuditBo;
import org.dromara.focus.domain.bo.FocusStageReviewBo;
import org.dromara.focus.domain.bo.FocusStageReviewCreateBo;
import org.dromara.focus.domain.bo.FocusStageReviewInvalidateBo;
import org.dromara.focus.domain.bo.FocusStageReviewRateBo;
import org.dromara.focus.domain.bo.FocusStageReviewReviseBo;
import org.dromara.focus.domain.bo.FocusStageReviewSubmitBo;
import org.dromara.focus.domain.vo.FocusStageReviewDetailVo;
import org.dromara.focus.domain.vo.FocusStageReviewVo;

/**
 * 阶段评量服务接口（F4.8 / UC-17 / T15 / AC-09）
 *
 * @author aiep-focus
 */
public interface IFocusStageReviewService {

    /** 评量分页列表（按儿童数据范围过滤） */
    TableDataInfo<FocusStageReviewVo> queryPageList(FocusStageReviewBo bo, PageQuery pageQuery);

    /** 评量详情（主表 + 评量项快照 + 训练参考） */
    FocusStageReviewDetailVo queryDetail(Long id);

    /** 为计划当前版本创建评量表并快照短期目标（同版本重复 40905） */
    Long create(FocusStageReviewCreateBo bo);

    /** 逐条评分（仅待评可写；评量项只来自快照不可增删） */
    void rate(Long id, FocusStageReviewRateBo bo);

    /** 提交复核（全部评量项已选达成程度） */
    void submit(Long id, FocusStageReviewSubmitBo bo);

    /** 复核（通过计算达成率参考值、联动目标状态并发布 StageReviewConfirmedEvent；退回需填意见） */
    void audit(Long id, FocusStageReviewAuditBo bo);

    /** 作废评量（仅待评 / 待复核可作废） */
    void invalidate(Long id, FocusStageReviewInvalidateBo bo);

    /** 一键带入修订：基于已确认评量生成 vN+1 计划草稿并带入调整建议，返回新草稿ID */
    Long revisePlan(Long id, FocusStageReviewReviseBo bo);
}