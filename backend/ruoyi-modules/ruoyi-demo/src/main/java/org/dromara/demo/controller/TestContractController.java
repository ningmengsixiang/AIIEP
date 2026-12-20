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
import org.dromara.demo.domain.bo.TestContractBo;
import org.dromara.demo.domain.vo.TestContractVo;
import org.dromara.demo.service.ITestContractService;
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
 * 测试复杂表单(合同)Controller
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/demo/contract")
public class TestContractController extends BaseController {

    private final ITestContractService testContractService;

    /**
     * 查询合同列表
     */
    @SaCheckPermission("demo:contract:list")
    @GetMapping("/list")
    public TableDataInfo<TestContractVo> list(@Validated(QueryGroup.class) TestContractBo bo, PageQuery pageQuery) {
        return testContractService.queryPageList(bo, pageQuery);
    }

    /**
     * 获取合同详细信息
     */
    @SaCheckPermission("demo:contract:query")
    @GetMapping("/{id}")
    public R<TestContractVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable("id") Long id) {
        return R.ok(testContractService.queryById(id));
    }

    /**
     * 新增合同
     */
    @SaCheckPermission("demo:contract:add")
    @Log(title = "测试复杂表单", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody TestContractBo bo) {
        return toAjax(testContractService.insertByBo(bo));
    }

    /**
     * 修改合同
     */
    @SaCheckPermission("demo:contract:edit")
    @Log(title = "测试复杂表单", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody TestContractBo bo) {
        return toAjax(testContractService.updateByBo(bo));
    }

    /**
     * 删除合同
     */
    @SaCheckPermission("demo:contract:remove")
    @Log(title = "测试复杂表单", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return toAjax(testContractService.deleteWithValidByIds(Arrays.asList(ids)));
    }
}
