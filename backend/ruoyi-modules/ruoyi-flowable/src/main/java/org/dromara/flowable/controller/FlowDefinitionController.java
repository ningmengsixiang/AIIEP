package org.dromara.flowable.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.ObjectUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.flowable.common.FlowTenantHelper;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.repository.ProcessDefinitionQuery;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程定义(已部署的流程, 租户隔离)
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/flow/definition")
public class FlowDefinitionController extends BaseController {

    private final RepositoryService repositoryService;

    @SaCheckPermission("flow:definition:list")
    @GetMapping("/list")
    public TableDataInfo<Map<String, Object>> list(@RequestParam(required = false) String name, PageQuery pageQuery) {
        ProcessDefinitionQuery query = repositoryService.createProcessDefinitionQuery()
            .processDefinitionTenantId(FlowTenantHelper.tenant())
            .latestVersion()
            .orderByProcessDefinitionKey().asc();
        if (StringUtils.isNotEmpty(name)) {
            query.processDefinitionNameLike("%" + name + "%");
        }
        long total = query.count();
        int pageNum = ObjectUtil.defaultIfNull(pageQuery.getPageNum(), 1);
        int pageSize = ObjectUtil.defaultIfNull(pageQuery.getPageSize(), 10);
        List<ProcessDefinition> list = query.listPage((pageNum - 1) * pageSize, pageSize);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ProcessDefinition pd : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", pd.getId());
            row.put("name", pd.getName());
            row.put("key", pd.getKey());
            row.put("version", pd.getVersion());
            row.put("category", pd.getCategory());
            row.put("deploymentId", pd.getDeploymentId());
            row.put("suspended", pd.isSuspended());
            rows.add(row);
        }
        return new TableDataInfo<>(rows, total);
    }

    @SaCheckPermission("flow:definition:query")
    @GetMapping("/xml/{id}")
    public R<Map<String, Object>> xml(@PathVariable String id) throws Exception {
        ProcessDefinition pd = scopedDefinition(id);
        if (pd == null) {
            return R.fail("流程定义不存在");
        }
        try (InputStream in = repositoryService.getProcessModel(id)) {
            Map<String, Object> data = new HashMap<>();
            data.put("id", id);
            data.put("name", pd.getName());
            data.put("xml", new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return R.ok(data);
        }
    }

    @SaCheckPermission("flow:definition:edit")
    @Log(title = "流程定义", businessType = BusinessType.UPDATE)
    @PutMapping("/state/{id}")
    public R<Void> state(@PathVariable String id, @RequestParam boolean active) {
        if (scopedDefinition(id) == null) {
            return R.fail("流程定义不存在");
        }
        if (active) {
            repositoryService.activateProcessDefinitionById(id, true, null);
        } else {
            repositoryService.suspendProcessDefinitionById(id, true, null);
        }
        return R.ok();
    }

    @SaCheckPermission("flow:definition:remove")
    @Log(title = "流程定义", businessType = BusinessType.DELETE)
    @DeleteMapping("/deployment/{deploymentId}")
    public R<Void> remove(@PathVariable String deploymentId) {
        Deployment deployment = repositoryService.createDeploymentQuery()
            .deploymentId(deploymentId)
            .deploymentTenantId(FlowTenantHelper.tenant())
            .singleResult();
        if (deployment == null) {
            return R.fail("流程部署不存在");
        }
        repositoryService.deleteDeployment(deploymentId, true);
        return R.ok();
    }

    private ProcessDefinition scopedDefinition(String id) {
        return repositoryService.createProcessDefinitionQuery()
            .processDefinitionId(id)
            .processDefinitionTenantId(FlowTenantHelper.tenant())
            .singleResult();
    }
}