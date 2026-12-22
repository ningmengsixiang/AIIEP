package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.domain.bo.FocusShareGrantActionBo;
import org.dromara.focus.domain.bo.FocusShareGrantBo;
import org.dromara.focus.domain.vo.FocusDataAccessLogVo;
import org.dromara.focus.domain.vo.FocusShareGrantDetailVo;
import org.dromara.focus.domain.vo.FocusShareGrantVo;
import org.dromara.focus.service.IFocusShareGrantService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 跨机构共享授权管理端接口（F19.4 / AC-38 / T28） */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/focus/share/grant")
public class FocusShareGrantController extends BaseController {

    private final IFocusShareGrantService shareGrantService;

    @SaCheckPermission("focus:shareGrant:query")
    @GetMapping("/list")
    public TableDataInfo<FocusShareGrantVo> list(FocusShareGrantBo bo, PageQuery pageQuery) {
        return shareGrantService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("focus:shareGrant:query")
    @GetMapping("/{id}")
    public R<FocusShareGrantDetailVo> detail(@PathVariable Long id) {
        return R.ok(shareGrantService.queryDetail(id));
    }

    @SaCheckPermission("focus:shareGrant:confirm")
    @Log(title = "共享授权接收确认", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/confirm-receive")
    public R<FocusShareGrantVo> confirmReceive(@PathVariable Long id,
                                               @RequestBody(required = false) FocusShareGrantActionBo bo) {
        return R.ok(shareGrantService.confirmReceive(id, bo == null ? null : bo.getReason()));
    }

    @SaCheckPermission("focus:shareGrant:renew")
    @Log(title = "共享授权续期", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/renew")
    public R<FocusShareGrantVo> renew(@PathVariable Long id, @Valid @RequestBody FocusShareGrantActionBo bo) {
        return R.ok(shareGrantService.renew(id, bo));
    }

    @SaCheckPermission("focus:shareGrant:revoke")
    @Log(title = "共享授权撤回", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/revoke")
    public R<FocusShareGrantVo> revoke(@PathVariable Long id, @Valid @RequestBody FocusShareGrantActionBo bo) {
        return R.ok(shareGrantService.revoke(id, bo));
    }

    @SaCheckPermission("focus:shareGrant:accessLog")
    @GetMapping("/{id}/access-log")
    public R<List<FocusDataAccessLogVo>> accessLog(@PathVariable Long id) {
        return R.ok(shareGrantService.accessLogs(id));
    }
}
