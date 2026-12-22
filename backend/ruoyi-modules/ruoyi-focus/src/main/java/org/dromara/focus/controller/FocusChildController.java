package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusChildActionBo;
import org.dromara.focus.domain.bo.FocusChildBo;
import org.dromara.focus.domain.bo.FocusChildMembersBo;
import org.dromara.focus.domain.vo.FocusChildArchiveCheckVo;
import org.dromara.focus.domain.vo.FocusChildDetailVo;
import org.dromara.focus.domain.vo.FocusChildDuplicateVo;
import org.dromara.focus.domain.vo.FocusChildExportVo;
import org.dromara.focus.domain.vo.FocusChildOptionsVo;
import org.dromara.focus.domain.vo.FocusChildProfileVo;
import org.dromara.focus.domain.vo.FocusChildSensitiveVo;
import org.dromara.focus.domain.vo.FocusChildVo;
import org.dromara.focus.service.IFocusChildService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 儿童档案接口（F2.1 / F2.5 / F2.6，SDD 4.4 T06）
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/child")
public class FocusChildController extends BaseController {

    private final IFocusChildService childService;

    /** 表单选项：本租户部门与可选用户（教师 / 治疗师 / 医师） */
    @SaCheckPermission(value = {"focus:child:list", "focus:child:add", "focus:child:edit"}, mode = SaMode.OR)
    @GetMapping("/options")
    public R<FocusChildOptionsVo> options() {
        return R.ok(childService.queryOptions());
    }

    /** 儿童档案分页列表（按数据范围过滤，敏感字段脱敏） */
    @SaCheckPermission("focus:child:list")
    @GetMapping("/list")
    public TableDataInfo<FocusChildVo> list(FocusChildBo bo, PageQuery pageQuery) {
        return childService.queryPageList(bo, pageQuery);
    }

    /** 儿童档案详情（成员、同意摘要、计划摘要） */
    @SaCheckPermission("focus:child:query")
    @GetMapping("/{id}")
    public R<FocusChildDetailVo> detail(@PathVariable Long id) {
        return R.ok(childService.queryDetail(id));
    }

    /** 儿童 360° 全景档案（KPI、九维雷达、评估/训练趋势、当前计划目标、评量、观察与时间轴） */
    @SaCheckPermission("focus:child:query")
    @GetMapping("/{id}/profile")
    public R<FocusChildProfileVo> profile(@PathVariable Long id) {
        return R.ok(childService.queryProfile(id));
    }

    /** 查重提示（姓名 + 出生日期 + 证件后四位；仅提示不硬拦） */
    @SaCheckPermission("focus:child:list")
    @GetMapping("/check-duplicate")
    public R<List<FocusChildDuplicateVo>> checkDuplicate(
        @RequestParam String name,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
        @RequestParam(required = false) String certTail) {
        return R.ok(childService.checkDuplicate(name, birthDate, certTail));
    }

    /** 新增儿童档案（建档自动生成 child_no 并建立主责成员关系） */
    @SaCheckPermission("focus:child:add")
    @Log(title = "儿童档案", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated @RequestBody FocusChildBo bo) {
        return R.ok(childService.addChild(bo));
    }

    /** 修改儿童档案基础信息（归档后只读） */
    @SaCheckPermission("focus:child:edit")
    @Log(title = "儿童档案", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody FocusChildBo bo) {
        childService.editChild(bo);
        return R.ok();
    }

    /** 保存主责与团队成员（至少 1 名主责） */
    @SaCheckPermission("focus:child:edit")
    @Log(title = "儿童档案", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/members")
    public R<Void> saveMembers(@Validated @RequestBody FocusChildMembersBo bo) {
        childService.saveMembers(bo);
        return R.ok();
    }

    /** 暂停（在训 → 暂停，原因必填） */
    @SaCheckPermission("focus:child:edit")
    @Log(title = "儿童档案", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/pause")
    public R<Void> pause(@PathVariable Long id, @Validated @RequestBody(required = false) FocusChildActionBo bo) {
        childService.pause(id, bo);
        return R.ok();
    }

    /** 恢复在训（暂停 → 在训，同意须仍有效） */
    @SaCheckPermission("focus:child:edit")
    @Log(title = "儿童档案", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/resume")
    public R<Void> resume(@PathVariable Long id) {
        childService.resume(id);
        return R.ok();
    }

    /** 结案（在训 / 暂停 → 结案，原因必填；返回档案完整性检查结果用于提示缺项） */
    @SaCheckPermission("focus:child:edit")
    @Log(title = "儿童档案", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/close")
    public R<FocusChildArchiveCheckVo> close(@PathVariable Long id,
                                             @Validated @RequestBody(required = false) FocusChildActionBo bo) {
        return R.ok(childService.close(id, bo));
    }

    /** 归档（结案 → 归档，全档只读；完整性未通过须确认忽略） */
    @SaCheckPermission("focus:child:edit")
    @Log(title = "儿童档案", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/archive")
    public R<Void> archive(@PathVariable Long id, @Validated @RequestBody(required = false) FocusChildActionBo bo) {
        childService.archive(id, bo);
        return R.ok();
    }

    /** 作废（非归档 → 作废，软删；存在执行中计划时拒绝） */
    @SaCheckPermission("focus:child:edit")
    @Log(title = "儿童档案", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/invalidate")
    public R<Void> invalidate(@PathVariable Long id, @Validated @RequestBody(required = false) FocusChildActionBo bo) {
        childService.invalidate(id, bo);
        return R.ok();
    }

    /** 档案完整性检查（缺项列表） */
    @SaCheckPermission("focus:child:query")
    @GetMapping("/archive-check/{id}")
    public R<FocusChildArchiveCheckVo> archiveCheck(@PathVariable Long id) {
        return R.ok(childService.archiveCheck(id));
    }

    /** 导出档案包（PDF + JSON ZIP 上传 OSS，返回 15 分钟下载链接并写审计） */
    @SaCheckPermission("focus:child:export")
    @Log(title = "儿童档案导出", businessType = BusinessType.EXPORT)
    @RepeatSubmit()
    @PostMapping("/export/{id}")
    public R<FocusChildExportVo> export(@PathVariable Long id) {
        return R.ok(childService.exportArchive(id));
    }

    /** 查看敏感字段明文（证件号、监护人姓名、手机号；写审计 view_field） */
    @SaCheckPermission("focus:child:query")
    @GetMapping("/{id}/sensitive")
    public R<FocusChildSensitiveVo> sensitive(@PathVariable Long id) {
        return R.ok(childService.querySensitive(id));
    }
}