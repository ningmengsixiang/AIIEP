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
import org.dromara.demo.domain.bo.TestSearchBo;
import org.dromara.demo.domain.vo.TestSearchVo;
import org.dromara.demo.service.ITestSearchService;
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
 * 测试搜索Controller(多查询条件场景)
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/demo/search")
public class TestSearchController extends BaseController {

    private final ITestSearchService testSearchService;

    /**
     * 查询测试搜索列表
     */
    @SaCheckPermission("demo:search:list")
    @GetMapping("/list")
    public TableDataInfo<TestSearchVo> list(@Validated(QueryGroup.class) TestSearchBo bo, PageQuery pageQuery) {
        return testSearchService.queryPageList(bo, pageQuery);
    }

    /**
     * 获取测试搜索详细信息
     */
    @SaCheckPermission("demo:search:query")
    @GetMapping("/{id}")
    public R<TestSearchVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable("id") Long id) {
        return R.ok(testSearchService.queryById(id));
    }

    /**
     * 新增测试搜索
     */
    @SaCheckPermission("demo:search:add")
    @Log(title = "测试搜索", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody TestSearchBo bo) {
        return toAjax(testSearchService.insertByBo(bo));
    }

    /**
     * 修改测试搜索
     */
    @SaCheckPermission("demo:search:edit")
    @Log(title = "测试搜索", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody TestSearchBo bo) {
        return toAjax(testSearchService.updateByBo(bo));
    }

    /**
     * 删除测试搜索
     */
    @SaCheckPermission("demo:search:remove")
    @Log(title = "测试搜索", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return toAjax(testSearchService.deleteWithValidByIds(Arrays.asList(ids)));
    }
}
