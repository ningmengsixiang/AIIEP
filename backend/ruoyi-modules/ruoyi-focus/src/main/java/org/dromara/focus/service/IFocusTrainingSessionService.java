package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusChildSessionSyncBo;
import org.dromara.focus.domain.bo.FocusSessionAbortBo;
import org.dromara.focus.domain.bo.FocusSessionCorrectBo;
import org.dromara.focus.domain.bo.FocusSessionFinishBo;
import org.dromara.focus.domain.bo.FocusSessionStartBo;
import org.dromara.focus.domain.vo.FocusChildTrainDetailVo;
import org.dromara.focus.domain.vo.FocusSessionSummaryVo;
import org.dromara.focus.domain.vo.FocusSessionSyncResultVo;
import org.dromara.focus.domain.vo.FocusSessionVo;

import java.util.List;

/**
 * 训练场次聚合服务接口（TrainingSession，F6.1 / F6.3 / AC-14 / AC-20 / T18）。
 */
public interface IFocusTrainingSessionService {

    /** 训练记录分页列表（按儿童数据范围过滤） */
    TableDataInfo<FocusSessionVo> queryPageList(Long childId, Long planId, Long planItemId, String status,
                                                String source, String offlineFlag, String from, String to,
                                                String keyword, PageQuery pageQuery);

    /** 场次详情（含更正申请留痕） */
    FocusSessionVo queryDetail(Long id);

    /** 管理端开始场次（旁记 / 补录；sessionId 为空则生成 UUID，同 sessionId 幂等） */
    FocusSessionVo startSession(FocusSessionStartBo bo);

    /** 管理端完成场次（0→1，计算时长并按上限截断，发布 TrainingSessionCompleted） */
    FocusSessionVo finishSession(Long id, FocusSessionFinishBo bo);

    /** 管理端中止场次（0→2，记录原因与已发生时长，发布 TrainingSessionAborted） */
    FocusSessionVo abortSession(Long id, FocusSessionAbortBo bo);

    /** 提交更正申请（只写审计留痕，不覆盖原场次核心指标） */
    FocusSessionVo correctSession(Long id, FocusSessionCorrectBo bo);

    /** 训练汇总（次数、时长、出勤率、维度占比） */
    FocusSessionSummaryVo summary(Long childId, String from, String to);

    // ==================== 儿童端（严格 R18 负责关系） ====================

    /** 儿童端训练准备页 */
    FocusChildTrainDetailVo childTrainDetail(Long planItemId);

    /** 儿童端开始场次（严格负责关系、source 固定设备采集、sessionId 必填且幂等） */
    FocusSessionVo childStartSession(FocusSessionStartBo bo);

    /** 儿童端完成场次（按业务 sessionId 定位，严格负责关系） */
    FocusSessionVo childFinishSession(String sessionId, FocusSessionFinishBo bo);

    /** 儿童端中止场次（按业务 sessionId 定位，严格负责关系） */
    FocusSessionVo childAbortSession(String sessionId, FocusSessionAbortBo bo);

    /** 离线场次批量补传（按 session_id 幂等，存在即 duplicated 成功，不覆盖最早记录） */
    List<FocusSessionSyncResultVo> syncOfflineSessions(FocusChildSessionSyncBo bo);
}