package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusMeetingArchiveBo;
import org.dromara.focus.domain.bo.FocusMeetingBo;
import org.dromara.focus.domain.bo.FocusMeetingSaveBo;
import org.dromara.focus.domain.vo.FocusMeetingVo;
import org.dromara.focus.service.IFocusMeetingService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 团队会议接口（F4.5 / UC-16，SDD 4.4 T15）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/meeting")
public class FocusMeetingController extends BaseController {

    private final IFocusMeetingService meetingService;

    /** 团队会议分页列表（按儿童数据范围过滤） */
    @SaCheckPermission("focus:meeting:list")
    @GetMapping("/list")
    public TableDataInfo<FocusMeetingVo> list(FocusMeetingBo bo, PageQuery pageQuery) {
        return meetingService.queryPageList(bo, pageQuery);
    }

    /** 团队会议详情 */
    @SaCheckPermission("focus:meeting:list")
    @GetMapping("/{id}")
    public R<FocusMeetingVo> detail(@PathVariable Long id) {
        return R.ok(meetingService.queryDetail(id));
    }

    /** 新建团队会议（绑定当前计划与版本快照，参会人至少 2 人） */
    @SaCheckPermission("focus:meeting:add")
    @Log(title = "团队会议", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> create(@Validated @RequestBody FocusMeetingSaveBo bo) {
        return R.ok(meetingService.create(bo));
    }

    /** 修改团队会议（仅待补充纪要可改，不可跨计划） */
    @SaCheckPermission("focus:meeting:edit")
    @Log(title = "团队会议", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> update(@Validated @RequestBody FocusMeetingSaveBo bo) {
        meetingService.update(bo);
        return R.ok();
    }

    /** 归档团队会议（纪要 / 决议必填，归档后只读） */
    @SaCheckPermission("focus:meeting:archive")
    @Log(title = "团队会议", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/archive")
    public R<Void> archive(@PathVariable Long id, @Validated @RequestBody FocusMeetingArchiveBo bo) {
        meetingService.archive(id, bo);
        return R.ok();
    }
}