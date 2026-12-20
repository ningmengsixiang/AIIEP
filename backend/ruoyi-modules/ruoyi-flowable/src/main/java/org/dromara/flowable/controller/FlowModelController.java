package org.dromara.flowable.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.hutool.core.util.ObjectUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.flowable.common.FlowTenantHelper;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.Model;
import org.flowable.engine.repository.ModelQuery;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程模型(Flowable Model 增删改查与部署, 租户隔离)
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/flow/model")
public class FlowModelController extends BaseController {

    private final RepositoryService repositoryService;

    /** 新模型初始 BPMN: 开始 → 审批(超管角色第一人) → 结束, 含图形坐标 */
    private static final String DEFAULT_BPMN = """
        <?xml version="1.0" encoding="UTF-8"?>
        <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xmlns:flowable="http://flowable.org/bpmn"
          xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
          xmlns:omgdc="http://www.omg.org/spec/DD/20100524/DC"
          xmlns:omgdi="http://www.omg.org/spec/DD/20100524/DI"
          targetNamespace="http://flowable.org/bpmn">
          <process id="%s" name="%s" isExecutable="true">
            <startEvent id="startEvent1" name="开始"/>
            <userTask id="task1" name="审批" flowable:assignee="${flowAssignee.firstUserOfRole('superadmin')}"/>
            <endEvent id="endEvent1" name="结束"/>
            <sequenceFlow id="flow1" sourceRef="startEvent1" targetRef="task1"/>
            <sequenceFlow id="flow2" sourceRef="task1" targetRef="endEvent1"/>
          </process>
          <bpmndi:BPMNDiagram id="BPMNDiagram_1">
            <bpmndi:BPMNPlane id="BPMNPlane_1" bpmnElement="%s">
              <bpmndi:BPMNShape id="startEvent1_di" bpmnElement="startEvent1"><omgdc:Bounds x="172" y="102" width="36" height="36"/></bpmndi:BPMNShape>
              <bpmndi:BPMNShape id="task1_di" bpmnElement="task1"><omgdc:Bounds x="290" y="80" width="100" height="80"/></bpmndi:BPMNShape>
              <bpmndi:BPMNShape id="endEvent1_di" bpmnElement="endEvent1"><omgdc:Bounds x="472" y="102" width="36" height="36"/></bpmndi:BPMNShape>
              <bpmndi:BPMNEdge id="flow1_di" bpmnElement="flow1"><omgdi:waypoint x="208" y="120"/><omgdi:waypoint x="290" y="120"/></bpmndi:BPMNEdge>
              <bpmndi:BPMNEdge id="flow2_di" bpmnElement="flow2"><omgdi:waypoint x="390" y="120"/><omgdi:waypoint x="472" y="120"/></bpmndi:BPMNEdge>
            </bpmndi:BPMNPlane>
          </bpmndi:BPMNDiagram>
        </definitions>
        """;

    @SaCheckPermission("flow:model:list")
    @GetMapping("/list")
    public TableDataInfo<Map<String, Object>> list(@RequestParam(required = false) String name, PageQuery pageQuery) {
        ModelQuery query = repositoryService.createModelQuery()
            .modelTenantId(FlowTenantHelper.tenant())
            .orderByCreateTime().desc();
        if (StringUtils.isNotEmpty(name)) {
            query.modelNameLike("%" + name + "%");
        }
        long total = query.count();
        int pageNum = ObjectUtil.defaultIfNull(pageQuery.getPageNum(), 1);
        int pageSize = ObjectUtil.defaultIfNull(pageQuery.getPageSize(), 10);
        List<Model> models = query.listPage((pageNum - 1) * pageSize, pageSize);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Model m : models) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", m.getId());
            row.put("name", m.getName());
            row.put("key", m.getKey());
            row.put("category", m.getCategory());
            row.put("version", m.getVersion());
            row.put("createTime", m.getCreateTime());
            row.put("lastUpdateTime", m.getLastUpdateTime());
            row.put("deployed", repositoryService.createProcessDefinitionQuery()
                .processDefinitionKey(m.getKey())
                .processDefinitionTenantId(FlowTenantHelper.tenant()).count() > 0);
            rows.add(row);
        }
        return new TableDataInfo<>(rows, total);
    }

    @SaCheckPermission("flow:model:query")
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable String id) {
        Model model = scopedModel(id);
        if (model == null) {
            return R.fail("模型不存在");
        }
        byte[] source = repositoryService.getModelEditorSource(id);
        Map<String, Object> data = new HashMap<>();
        data.put("id", model.getId());
        data.put("name", model.getName());
        data.put("key", model.getKey());
        data.put("category", model.getCategory());
        data.put("xml", source == null ? "" : new String(source, StandardCharsets.UTF_8));
        return R.ok(data);
    }

    @SaCheckPermission("flow:model:add")
    @Log(title = "流程模型", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping
    public R<String> create(@RequestBody Map<String, String> body) {
        String name = body.get("name");
        String key = body.get("key");
        if (StringUtils.isEmpty(name) || StringUtils.isEmpty(key)) {
            return R.fail("模型名称与标识不能为空");
        }
        if (!key.matches("[a-zA-Z][a-zA-Z0-9_]*")) {
            return R.fail("模型标识须以字母开头,仅含字母数字下划线");
        }
        Model model = repositoryService.newModel();
        model.setName(name);
        model.setKey(key);
        model.setCategory(body.get("category"));
        model.setTenantId(FlowTenantHelper.tenant());
        repositoryService.saveModel(model);
        repositoryService.addModelEditorSource(model.getId(),
            DEFAULT_BPMN.formatted(key, name, key).getBytes(StandardCharsets.UTF_8));
        return R.ok("创建成功", model.getId());
    }

    @SaCheckPermission("flow:model:edit")
    @Log(title = "流程模型", businessType = BusinessType.UPDATE)
    @RepeatSubmit
    @PutMapping
    public R<Void> save(@RequestBody Map<String, String> body) {
        String id = body.get("id");
        String xml = body.get("xml");
        Model model = scopedModel(id);
        if (model == null) {
            return R.fail("模型不存在");
        }
        repositoryService.saveModel(model);
        repositoryService.addModelEditorSource(id, xml.getBytes(StandardCharsets.UTF_8));
        return R.ok();
    }

    @SaCheckPermission("flow:model:deploy")
    @Log(title = "流程模型", businessType = BusinessType.OTHER)
    @RepeatSubmit
    @PostMapping("/deploy/{id}")
    public R<String> deploy(@PathVariable String id) {
        Model model = scopedModel(id);
        if (model == null) {
            return R.fail("模型不存在");
        }
        byte[] source = repositoryService.getModelEditorSource(id);
        if (source == null || source.length == 0) {
            return R.fail("模型尚未设计流程,请先保存流程图");
        }
        // Spring Boot 可执行 jar 内 XSD 相对 include 处于 jar:nested: 协议下无法解析,
        // 部署跳过 Flowable 的 XML Schema 校验(仍会做 BPMN 结构与语义解析)
        Deployment deployment = repositoryService.createDeployment()
            .name(model.getName())
            .key(model.getKey())
            .tenantId(FlowTenantHelper.tenant())
            .addBytes(model.getKey() + ".bpmn20.xml", source)
            .disableSchemaValidation()
            .deploy();
        return R.ok("部署成功", deployment.getId());
    }

    @SaCheckPermission("flow:model:remove")
    @Log(title = "流程模型", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable String id) {
        if (scopedModel(id) == null) {
            return R.fail("模型不存在");
        }
        repositoryService.deleteModel(id);
        return R.ok();
    }

    private Model scopedModel(String id) {
        return repositoryService.createModelQuery()
            .modelId(id)
            .modelTenantId(FlowTenantHelper.tenant())
            .singleResult();
    }
}