package org.dromara.flowable.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.flowable.domain.FlowNotify;
import org.dromara.flowable.service.FlowNotifyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 流程通知(催办消息中心)
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/flow/notify")
public class FlowNotifyController extends BaseController {

    private final FlowNotifyService flowNotifyService;

    /** 我的消息列表(按接收人) */
    @SaCheckPermission("flow:notify:list")
    @GetMapping("/my")
    public TableDataInfo<FlowNotify> my(@RequestParam(required = false) String readFlag, PageQuery pageQuery) {
        List<FlowNotify> list = flowNotifyService.myList(readFlag);
        return TableDataInfo.build(list, pageQuery.build());
    }

    /** 未读消息数量 */
    @SaCheckPermission("flow:notify:list")
    @GetMapping("/unreadCount")
    public R<Map<String, Object>> unreadCount() {
        return R.ok(Map.of("count", flowNotifyService.unreadCount()));
    }

    /** 标记已读 */
    @SaCheckPermission("flow:notify:list")
    @PutMapping("/read/{ids}")
    public R<Void> read(@PathVariable Long[] ids) {
        flowNotifyService.markRead(ids);
        return R.ok();
    }
}
