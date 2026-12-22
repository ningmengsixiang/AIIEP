package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusEvalRefBo;
import org.dromara.focus.domain.bo.FocusEvalRefCreateBo;
import org.dromara.focus.domain.bo.FocusEvalRefReassessmentBo;
import org.dromara.focus.domain.vo.FocusEvalReassessmentVo;
import org.dromara.focus.domain.vo.FocusEvalReferenceVo;

/** 评估复用引用（F19.4 / AC-39 / T28） */
public interface IFocusEvalRefService {
    TableDataInfo<FocusEvalReferenceVo> queryPageList(FocusEvalRefBo bo, PageQuery pageQuery);
    FocusEvalReferenceVo add(FocusEvalRefCreateBo bo);
    FocusEvalReassessmentVo reassessment(Long id, FocusEvalRefReassessmentBo bo);
    int invalidateByGrant(Long grantId);
}
