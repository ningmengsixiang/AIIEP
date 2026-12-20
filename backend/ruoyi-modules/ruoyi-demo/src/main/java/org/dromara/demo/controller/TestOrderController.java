package org.dromara.demo.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.core.validate.QueryGroup;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.demo.domain.bo.TestOrderBo;
import org.dromara.demo.domain.vo.TestOrderVo;
import org.dromara.demo.service.ITestOrderService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

/**
 * 测试主从(订单)Controller
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/demo/order")
public class TestOrderController extends BaseController {

    private final ITestOrderService testOrderService;

    /**
     * 查询订单列表
     */
    @SaCheckPermission("demo:order:list")
    @GetMapping("/list")
    public TableDataInfo<TestOrderVo> list(@Validated(QueryGroup.class) TestOrderBo bo, PageQuery pageQuery) {
        return testOrderService.queryPageList(bo, pageQuery);
    }

    /**
     * 获取订单详细信息(含明细)
     */
    @SaCheckPermission("demo:order:query")
    @GetMapping("/{id}")
    public R<TestOrderVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable("id") Long id) {
        return R.ok(testOrderService.queryById(id));
    }

    /**
     * 新增订单
     */
    @SaCheckPermission("demo:order:add")
    @Log(title = "测试主从", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody TestOrderBo bo) {
        return toAjax(testOrderService.insertByBo(bo));
    }

    /**
     * 修改订单
     */
    @SaCheckPermission("demo:order:edit")
    @Log(title = "测试主从", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody TestOrderBo bo) {
        return toAjax(testOrderService.updateByBo(bo));
    }

    /**
     * 删除订单(连同明细)
     */
    @SaCheckPermission("demo:order:remove")
    @Log(title = "测试主从", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return toAjax(testOrderService.deleteWithValidByIds(Arrays.asList(ids)));
    }
}
