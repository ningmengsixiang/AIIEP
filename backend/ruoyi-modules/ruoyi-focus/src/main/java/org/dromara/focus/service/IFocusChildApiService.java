package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusChildAssessmentItemBo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusChildAssessDetailVo;
import org.dromara.focus.domain.vo.FocusChildMeVo;
import org.dromara.focus.domain.vo.FocusChildTasksVo;

/**
 * 儿童端接口服务（F3.11 / F6.9 / R18，T13）
 *
 * <p>只服务当前登录操作人负责儿童的已安排评估任务；不接受任意 childId 查询，
 * 不暴露档案列表、得分、分级与复核信息。</p>
 *
 * @author aiep-focus
 */
public interface IFocusChildApiService {

    /** 当前操作人、租户与儿童端开关（登录即可） */
    FocusChildMeVo me();

    /** 待开始评估任务（当前操作人负责儿童、状态 0/1、同意有效） */
    FocusChildTasksVo tasks();

    /** 评估任务详情（任务卡片、指导语、已有记录） */
    FocusChildAssessDetailVo assessDetail(Long id);

    /** 记录一项表现（复用评估 recordItem，固定 itemKey=child:{taskId}、来源=2） */
    FocusAssessmentItemVo recordItem(Long id, FocusChildAssessmentItemBo bo);
}
