package org.dromara.focus.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.config.ParentAuthInterceptor;
import org.dromara.focus.domain.bo.*;
import org.dromara.focus.domain.vo.FocusHomeTaskVo;
import org.dromara.focus.domain.vo.FocusSupervisionAppointmentVo;
import org.dromara.focus.service.IFocusHomeTaskService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 家长端 H5 家庭任务 / 打卡 / 督导接口（/api/parent，T32）。
 *
 * <p>所有接口由 {@link ParentAuthInterceptor} 校验家长 token，服务层逐次校验本人有效绑定。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/parent")
public class FocusParentTaskController extends BaseController {

    private final IFocusHomeTaskService homeTaskService;

    @GetMapping("/tasks")
    public R<Map<String, Object>> tasks(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                        @RequestParam(required = false) String tab,
                                        @RequestParam(required = false) String status,
                                        @RequestParam(required = false) Long childId) {
        return R.ok(homeTaskService.parentTasks(guardianId, tab, status, childId));
    }

    @GetMapping("/tasks/{id}")
    public R<FocusHomeTaskVo> taskDetail(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                         @PathVariable Long id) {
        return R.ok(homeTaskService.parentTaskDetail(guardianId, id));
    }

    @PostMapping("/tasks/{id}/checkin")
    public R<FocusHomeTaskVo> checkin(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                      @PathVariable Long id,
                                      @Validated @RequestBody FocusHomeTaskCheckinBo bo) {
        return R.ok(homeTaskService.parentCheckin(guardianId, id, bo));
    }

    @PostMapping("/tasks/{id}/message")
    public R<FocusHomeTaskVo> message(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                      @PathVariable Long id,
                                      @Validated @RequestBody FocusHomeTaskMessageBo bo) {
        return R.ok(homeTaskService.parentMessage(guardianId, id, bo));
    }

    @PostMapping("/tasks/{id}/supervision")
    public R<FocusSupervisionAppointmentVo> applySupervision(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id,
        @Validated @RequestBody FocusSupervisionApplyBo bo) {
        return R.ok(homeTaskService.parentSupervisionApply(guardianId, id, bo));
    }

    @GetMapping("/supervisions")
    public R<List<FocusSupervisionAppointmentVo>> supervisions(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @RequestParam(required = false) Long childId) {
        return R.ok(homeTaskService.parentSupervisions(guardianId, childId));
    }

    @PostMapping("/supervisions/{id}/cancel")
    public R<FocusSupervisionAppointmentVo> cancelSupervision(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id,
        @Validated @RequestBody FocusSupervisionCancelBo bo) {
        return R.ok(homeTaskService.parentCancelSupervision(guardianId, id, bo));
    }

    @PostMapping("/files/upload")
    public R<Map<String, Object>> upload(@RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
                                         @RequestParam("file") MultipartFile file,
                                         @RequestParam(value = "kind", required = false) String kind) {
        return R.ok(homeTaskService.parentUpload(file, kind));
    }
}
