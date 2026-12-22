package org.dromara.focus.service;

import org.dromara.focus.domain.vo.FocusGuardianGrantViewVo;
import org.dromara.focus.domain.vo.FocusTimelineAuditVo;
import org.dromara.focus.domain.vo.FocusTimelineVo;

import java.util.List;
import java.util.Map;

/**
 * 儿童 360 时间轴与家长授权中心管理侧只读服务（F19.2 / F19.9 / AC-62 / AC-69 / T30）。
 *
 * @author aiep-focus
 */
public interface IFocusTimelineService {

    /** 360 时间轴：9 类事件 UNION，支持类型 / 时间筛选，跨机构按授权展示或占位 */
    FocusTimelineVo queryTimeline(Long childId, String types, String beginTime, String endTime);

    /** 时间轴关联审计摘要（操作审计 + 共享访问日志，操作人脱敏） */
    Map<String, Object> queryChildAudit(Long childId, Integer limit);

    /** 家长授权中心管理侧只读视图：授权范围 / 期限 / 剩余天数 / 最近访问 / 撤回续期留痕 */
    FocusGuardianGrantViewVo queryGuardianGrants(Long childId);
}