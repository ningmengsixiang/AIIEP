package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusDataGrantBo;
import org.dromara.focus.domain.bo.FocusDataGrantCreateBo;
import org.dromara.focus.domain.bo.FocusDataGrantRevokeBo;
import org.dromara.focus.domain.vo.FocusDataGrantVo;
import org.dromara.focus.domain.vo.FocusGrantReadVo;
import org.dromara.focus.service.IFocusDataGrantService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 跨机构只读授权接口（F0.4 / T08）
 *
 * <p>授权方：/list 本机构发出的授权、POST 创建、/{id}/revoke 撤销；
 * 接收方：/received 本机构收到的有效授权、/read/{childId}?scope= 跨租户只读。</p>
 *
 * @author aiep-focus
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/data-grant")
public class FocusDataGrantController extends BaseController {

    private final IFocusDataGrantService dataGrantService;

    /** 授权方：本机构发出的授权列表 */
    @SaCheckPermission("focus:dataGrant:list")
    @GetMapping("/list")
    public TableDataInfo<FocusDataGrantVo> list(FocusDataGrantBo bo, PageQuery pageQuery) {
        return dataGrantService.querySentPageList(bo, pageQuery);
    }

    /** 接收方：本机构收到的有效授权列表 */
    @SaCheckPermission("focus:dataGrant:list")
    @GetMapping("/received")
    public TableDataInfo<FocusDataGrantVo> received(FocusDataGrantBo bo, PageQuery pageQuery) {
        return dataGrantService.queryReceivedPageList(bo, pageQuery);
    }

    /** 创建授权（仅机构管理员；须监护人同意「向转介机构共享」） */
    @SaCheckPermission("focus:dataGrant:add")
    @Log(title = "跨机构授权", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Valid @RequestBody FocusDataGrantCreateBo bo) {
        return R.ok(dataGrantService.create(bo));
    }

    /** 撤销授权（立即生效） */
    @SaCheckPermission("focus:dataGrant:revoke")
    @Log(title = "跨机构授权", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/{id}/revoke")
    public R<Void> revoke(@PathVariable Long id, @Valid @RequestBody FocusDataGrantRevokeBo bo) {
        dataGrantService.revoke(id, bo);
        return R.ok();
    }

    /** 跨租户只读：按 scope 返回允许的档案摘要 / 评估 / 计划 / 报告（每次读取写 read_cross 审计） */
    @SaCheckPermission("focus:dataGrant:list")
    @GetMapping("/read/{childId}")
    public R<FocusGrantReadVo> read(@PathVariable Long childId,
                                    @RequestParam Integer scope) {
        return R.ok(dataGrantService.read(childId, scope));
    }
}