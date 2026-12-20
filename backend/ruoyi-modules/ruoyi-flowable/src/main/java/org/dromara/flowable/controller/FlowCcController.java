package org.dromara.flowable.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.flowable.domain.FlowCc;
import org.dromara.flowable.service.FlowCcService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 流程抄送(我的抄送 / 已读标记)
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/flow/cc")
public class FlowCcController extends BaseController {

    private final FlowCcService flowCcService;

    /** 我的抄送列表(按接收人) */
    @SaCheckPermission("flow:cc:list")
    @GetMapping("/my")
    public TableDataInfo<FlowCc> my(@RequestParam(required = false) String readFlag, PageQuery pageQuery) {
        List<FlowCc> list = flowCcService.myList(readFlag);
        return TableDataInfo.build(list, pageQuery.build());
    }

    /** 未读抄送数量 */
    @SaCheckPermission("flow:cc:list")
    @GetMapping("/unreadCount")
    public R<Map<String, Object>> unreadCount() {
        return R.ok(Map.of("count", flowCcService.unreadCount()));
    }

    /** 标记已读 */
    @SaCheckPermission("flow:cc:list")
    @PutMapping("/read/{ids}")
    public R<Void> read(@PathVariable Long[] ids) {
        flowCcService.markRead(ids);
        return R.ok();
    }
}
