package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.*;
import org.dromara.focus.domain.vo.FocusHomeTaskVo;
import org.dromara.focus.domain.vo.FocusSupervisionAppointmentVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 家庭任务与远程督导服务（F17.2 / F17.4 / F17.9 / T32）。
 *
 * @author aiep-focus
 */
public interface IFocusHomeTaskService {

    // ==================== 管理端 ====================

    TableDataInfo<FocusHomeTaskVo> queryPageList(FocusHomeTaskBo bo, PageQuery pageQuery);

    FocusHomeTaskVo issue(FocusHomeTaskSaveBo bo);

    List<FocusHomeTaskVo> issueBatch(FocusHomeTaskBatchBo bo);

    FocusHomeTaskVo detail(Long id);

    FocusHomeTaskVo update(Long id, FocusHomeTaskEditBo bo);

    FocusHomeTaskVo close(Long id, FocusHomeTaskActionBo bo);

    FocusHomeTaskVo comment(Long id, FocusHomeTaskCommentBo bo);

    FocusHomeTaskVo confirmSupervision(Long taskId, FocusHomeTaskActionBo bo);

    FocusHomeTaskVo finishSupervision(Long taskId, FocusHomeTaskActionBo bo);

    FocusHomeTaskVo cancelSupervision(Long taskId, FocusHomeTaskActionBo bo);

    Map<String, Object> uploadMedia(MultipartFile file, String kind);

    // ==================== 家长端 H5 ====================

    Map<String, Object> parentTasks(Long guardianId, String tab, String status, Long childId);

    FocusHomeTaskVo parentTaskDetail(Long guardianId, Long taskId);

    FocusHomeTaskVo parentCheckin(Long guardianId, Long taskId, FocusHomeTaskCheckinBo bo);

    FocusHomeTaskVo parentMessage(Long guardianId, Long taskId, FocusHomeTaskMessageBo bo);

    FocusSupervisionAppointmentVo parentSupervisionApply(Long guardianId, Long taskId, FocusSupervisionApplyBo bo);

    List<FocusSupervisionAppointmentVo> parentSupervisions(Long guardianId, Long childId);

    FocusSupervisionAppointmentVo parentCancelSupervision(Long guardianId, Long appointmentId, FocusSupervisionCancelBo bo);

    Map<String, Object> parentUpload(MultipartFile file, String kind);

    // ==================== 定时任务 ====================

    /** 到期无打卡 0→3；到期超 48 小时 0/3→4 已关闭；幂等，返回状态变更条数 */
    int expireOverdue();
}
