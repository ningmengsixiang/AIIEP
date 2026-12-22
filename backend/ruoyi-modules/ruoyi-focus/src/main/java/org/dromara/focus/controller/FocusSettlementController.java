package org.dromara.focus.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusSettlementBo;
import org.dromara.focus.domain.vo.FocusSettlementVo;
import org.dromara.focus.service.IFocusSettlementService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 月度救助结算接口（F9.3 / T23）。
 *
 * @author aiep-focus
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/focus/rescue/settlement")
public class FocusSettlementController {

    private final IFocusSettlementService settlementService;

    @SaCheckPermission("focus:settlement:list")
    @GetMapping({"", "/list"})
    public TableDataInfo<FocusSettlementVo> list(FocusSettlementBo bo, PageQuery pageQuery) {
        return settlementService.queryPageList(bo, pageQuery);
    }

    @SaCheckPermission("focus:settlement:list")
    @GetMapping("/{id}")
    public R<FocusSettlementVo> get(@PathVariable Long id) {
        return R.ok(settlementService.queryById(id));
    }

    @SaCheckPermission("focus:settlement:generate")
    @Log(title = "月度结算生成", businessType = BusinessType.INSERT)
    @PostMapping("/generate")
    public R<Long> generate(@RequestBody FocusSettlementBo bo) {
        return R.ok(settlementService.generate(bo));
    }

    @SaCheckPermission("focus:settlement:confirm")
    @Log(title = "月度结算确认", businessType = BusinessType.UPDATE)
    @PostMapping("/{id}/confirm")
    public R<FocusSettlementVo> confirm(@PathVariable Long id) {
        return R.ok(settlementService.confirm(id));
    }
}