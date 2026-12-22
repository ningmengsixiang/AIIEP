package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusChildAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusChildSessionSyncBo;
import org.dromara.focus.domain.bo.FocusSessionAbortBo;
import org.dromara.focus.domain.bo.FocusSessionFinishBo;
import org.dromara.focus.domain.bo.FocusSessionStartBo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusChildAssessDetailVo;
import org.dromara.focus.domain.vo.FocusChildMeVo;
import org.dromara.focus.domain.vo.FocusChildTasksVo;
import org.dromara.focus.domain.vo.FocusChildTrainDetailVo;
import org.dromara.focus.domain.vo.FocusSessionSyncResultVo;
import org.dromara.focus.domain.vo.FocusSessionVo;

import java.util.List;

/**
 * 儿童端接口服务（F3.11 / F6.9 / R18，T13 / T18）
 *
 * <p>只服务当前登录操作人负责儿童的已安排评估与生效训练任务；不接受任意 childId 列表查询，
 * 不暴露档案列表、评估得分、分级与复核信息。</p>
 *
 * @author aiep-focus
 */
public interface IFocusChildApiService {

    /** 当前操作人、租户与儿童端开关（登录即可） */
    FocusChildMeVo me();

    /** 待开始任务（评估 0/1 + 生效训练计划项，当前操作人负责儿童、同意有效） */
    FocusChildTasksVo tasks();

    /** 评估任务详情（任务卡片、指导语、已有记录） */
    FocusChildAssessDetailVo assessDetail(Long id);

    /** 记录一项表现（复用评估 recordItem，固定 itemKey=child:{taskId}、来源=2） */
    FocusAssessmentItemVo recordItem(Long id, FocusChildAssessmentItemBo bo);

    /** 训练准备页（关卡、目标说明、时长、成人陪同提示） */
    FocusChildTrainDetailVo trainDetail(Long planItemId);

    /** 开始训练场次（严格负责关系，sessionId 幂等） */
    FocusSessionVo startSession(FocusSessionStartBo bo);

    /** 完成训练场次（按业务 sessionId，严格负责关系） */
    FocusSessionVo finishSession(String sessionId, FocusSessionFinishBo bo);

    /** 中止训练场次（按业务 sessionId，严格负责关系） */
    FocusSessionVo abortSession(String sessionId, FocusSessionAbortBo bo);

    /** 离线场次批量补传（按 session_id 幂等，返回逐条 created / duplicated） */
    List<FocusSessionSyncResultVo> syncSessions(FocusChildSessionSyncBo bo);
}