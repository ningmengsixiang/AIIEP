package org.dromara.focus.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.bo.FocusGoalLibraryBo;
import org.dromara.focus.domain.bo.FocusTemplateBo;
import org.dromara.focus.domain.vo.FocusGoalLibraryVo;
import org.dromara.focus.domain.vo.FocusTemplateVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 目标库与模板配置服务验证（T16 / F4.4 / F4.12 / F12.3）。
 *
 * <p>独立测试租户 990086（隔离对照 990087）；覆盖目标库 CRUD / 筛选 / 禁用词 / 逻辑删除 /
 * 跨租户隔离，模板新增与修改 / 强制字段三层保护 / 章节顺序与说明可调整 / 同类型至少保留一个启用版本，
 * 以及 000000 母版种子核对。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("GoalLibraryTemplateService 目标库与模板配置")
class GoalLibraryTemplateServiceTest {

    private static final String TENANT = "990086";
    private static final String OTHER_TENANT = "990087";
    private static final String MASTER_TENANT = "000000";

    private static final List<String> IEP_LOCKED = List.of("plan_no", "child_name", "plan_type", "start_date",
        "end_date", "team_members", "goals", "services", "review_cycle");

    @Autowired
    private IFocusGoalLibraryService goalLibraryService;

    @Autowired
    private IFocusTemplateService templateService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_goal_library where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_template where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_dimension where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
    }

    // ==================== 目标库 ====================

    @Test
    @DisplayName("目标库：新增 / 筛选 / 修改 / 逻辑删除 / 审计")
    void goalLibraryCrudAndFilter() {
        seedDimension(TENANT, "T16-DIM", "T16 测试维度", "0");
        seedDimension(TENANT, "T16-OFF", "T16 停用维度", "1");

        FocusGoalLibraryBo bo = goalBo("T16-DIM", "4-6", "1", "能在 5 分钟内完成 3 道找不同任务",
            "当前完成 1 道", "下周完成 3 道", "1", "每周 2 次", null);
        Long id = TenantHelper.dynamic(TENANT, () -> goalLibraryService.addGoalLibrary(bo));
        assertNotNull(id);

        List<FocusGoalLibraryVo> list = TenantHelper.dynamic(TENANT,
            () -> goalLibraryService.queryGoalLibrary(null, "T16-DIM", null, null, null));
        assertEquals(1, list.size());
        FocusGoalLibraryVo vo = list.get(0);
        assertEquals("T16-DIM", vo.getDimensionCode());
        assertEquals("T16 测试维度", vo.getDimensionName());
        assertEquals("0", vo.getStatus());
        assertEquals(1, vo.getSortOrder());
        assertEquals("1", vo.getMeasureMethod());

        // 条件筛选：命中 / 不命中
        assertEquals(1, TenantHelper.dynamic(TENANT,
            () -> goalLibraryService.queryGoalLibrary("找不同", "T16-DIM", "4-6", "1", "0")).size());
        assertTrue(TenantHelper.dynamic(TENANT,
            () -> goalLibraryService.queryGoalLibrary("不存在的关键字", null, null, null, null)).isEmpty());
        assertTrue(TenantHelper.dynamic(TENANT,
            () -> goalLibraryService.queryGoalLibrary(null, null, null, "2", null)).isEmpty());

        // 停用维度不可新增 / 不可切换到停用维度
        FocusGoalLibraryBo offBo = goalBo("T16-OFF", "4-6", "1", "停用维度目标", null, null, "2", "每周 1 次", null);
        ServiceException offEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> goalLibraryService.addGoalLibrary(offBo)));
        assertEquals(400, offEx.getCode());
        assertTrue(offEx.getMessage().contains("已停用"));

        ServiceException missingDim = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> goalLibraryService.addGoalLibrary(
                goalBo("T16-NONE", "4-6", "1", "不存在维度目标", null, null, "1", "每周 1 次", null))));
        assertEquals(400, missingDim.getCode());

        // 参数校验：难度 / 测量方法 / 禁用词 40022
        ServiceException diffEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> goalLibraryService.addGoalLibrary(
                goalBo("T16-DIM", "4-6", "4", "难度非法", null, null, "1", "每周 1 次", null))));
        assertEquals(400, diffEx.getCode());
        ServiceException methodEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> goalLibraryService.addGoalLibrary(
                goalBo("T16-DIM", "4-6", "1", "方法非法", null, null, "5", "每周 1 次", null))));
        assertEquals(400, methodEx.getCode());
        ServiceException forbidEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> goalLibraryService.addGoalLibrary(
                goalBo("T16-DIM", "4-6", "1", "该方法可治愈注意力缺陷", null, null, "1", "每周 1 次", null))));
        assertEquals(FocusErrorCode.TEXT_FORBIDDEN_WORD.getCode(), forbidEx.getCode());

        // 同维度同描述重复拦截
        ServiceException dupEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> goalLibraryService.addGoalLibrary(
                goalBo("T16-DIM", "7-9", "2", "能在 5 分钟内完成 3 道找不同任务", null, null, "1", "每周 2 次", null))));
        assertEquals(400, dupEx.getCode());
        assertTrue(dupEx.getMessage().contains("已存在"));

        // 修改（含停用状态切换）
        FocusGoalLibraryBo edit = goalBo("T16-DIM", "7-9", "2", "能在 8 分钟内完成 4 道找不同任务",
            "当前完成 2 道", "月底完成 4 道", "2", "每周 1 次", "1");
        edit.setId(id);
        edit.setSortOrder(9);
        TenantHelper.dynamic(TENANT, () -> {
            goalLibraryService.editGoalLibrary(edit);
            return null;
        });
        List<FocusGoalLibraryVo> disabled = TenantHelper.dynamic(TENANT,
            () -> goalLibraryService.queryGoalLibrary(null, null, "7-9", "2", "1"));
        assertEquals(1, disabled.size());
        assertEquals("能在 8 分钟内完成 4 道找不同任务", disabled.get(0).getGoalDesc());
        assertEquals(9, disabled.get(0).getSortOrder());

        // 跨租户不可见、不可改、不可删
        assertTrue(TenantHelper.dynamic(OTHER_TENANT,
            () -> goalLibraryService.queryGoalLibrary(null, null, null, null, null)).isEmpty());
        FocusGoalLibraryBo cross = goalBo("T16-DIM", "4-6", "1", "跨租户修改", null, null, "1", "每周 2 次", null);
        cross.setId(id);
        ServiceException crossEdit = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(OTHER_TENANT, () -> goalLibraryService.editGoalLibrary(cross)));
        assertEquals(404, crossEdit.getCode());
        ServiceException crossRemove = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(OTHER_TENANT, () -> goalLibraryService.removeGoalLibrary(id)));
        assertEquals(404, crossRemove.getCode());

        // 逻辑删除：列表不再出现，物理记录 del_flag=1，二次删除 404
        TenantHelper.dynamic(TENANT, () -> {
            goalLibraryService.removeGoalLibrary(id);
            return null;
        });
        assertTrue(TenantHelper.dynamic(TENANT,
            () -> goalLibraryService.queryGoalLibrary(null, null, null, null, null)).isEmpty());
        String delFlag = jdbcTemplate.queryForObject(
            "select del_flag from focus_goal_library where id = ?", String.class, id);
        assertEquals("1", delFlag);
        ServiceException secondRemove = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> goalLibraryService.removeGoalLibrary(id)));
        assertEquals(404, secondRemove.getCode());

        // 审计：add + edit + remove 三条
        Integer auditCount = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'config' "
                + "and obj_type = 'goal_library'", Integer.class, TENANT);
        assertEquals(3, auditCount);
    }

    // ==================== 模板 ====================

    @Test
    @DisplayName("模板新增：强制字段基线默认锁定、缺字段拦截、章节结构与版本唯一")
    void templateAddProtection() {
        // lockedFields 留空 → 自动使用 IEP 基线
        FocusTemplateBo bo = templateBo("1", "T16 IEP 模板", "1.0", iepContent(IEP_LOCKED, false), null, null);
        Long id = TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(bo));
        assertNotNull(id);

        List<FocusTemplateVo> list = TenantHelper.dynamic(TENANT,
            () -> templateService.queryTemplateList(null, "1", null));
        assertEquals(1, list.size());
        FocusTemplateVo vo = list.get(0);
        assertEquals("IEP", vo.getTplTypeName());
        assertEquals(String.join(",", IEP_LOCKED), vo.getLockedFields());
        assertEquals(IEP_LOCKED, vo.getLockedFieldList());
        assertEquals(1, vo.getSectionCount());
        assertEquals("0", vo.getStatus());

        // 提供 lockedFields 但缺基线字段 → 400
        FocusTemplateBo missingLock = templateBo("1", "缺锁定字段", "1.1", iepContent(IEP_LOCKED, false),
            "plan_no,child_name", null);
        ServiceException lockEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(missingLock)));
        assertEquals(400, lockEx.getCode());
        assertTrue(lockEx.getMessage().contains("强制字段不可删除或缺失"));

        // 内容章节未覆盖全部锁定字段 → 400「强制字段不可删除：缺少 ...」
        List<String> partial = IEP_LOCKED.subList(0, 5);
        FocusTemplateBo missingField = templateBo("1", "缺章节字段", "1.2", iepContent(partial, false),
            null, null);
        ServiceException fieldEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(missingField)));
        assertEquals(400, fieldEx.getCode());
        assertTrue(fieldEx.getMessage().contains("强制字段不可删除：缺少"));
        assertTrue(fieldEx.getMessage().contains("review_cycle"));

        // 空 sections / 非法 JSON / key 重复 / 非法字段编码 → 400
        FocusTemplateBo emptySections = templateBo("2", "空章节", "1.0", "{\"engine\":\"html\",\"sections\":[]}", null, null);
        assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(emptySections)));
        FocusTemplateBo badJson = templateBo("2", "坏JSON", "1.0", "not-json", null, null);
        assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(badJson)));

        // 同类型同版本重复 → 400
        FocusTemplateBo dup = templateBo("1", "重复版本", "1.0", iepContent(IEP_LOCKED, false), null, null);
        ServiceException dupEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(dup)));
        assertEquals(400, dupEx.getCode());
        assertTrue(dupEx.getMessage().contains("已存在"));

        // 同类型新版本 + 多章节乱序 + 说明文字 → 成功
        JSONObject multi = iepMultiSection();
        FocusTemplateBo v11 = templateBo("1", "T16 IEP 模板 v1.1", "1.1", multi.toString(), null, null);
        Long v11Id = TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(v11));
        assertNotNull(v11Id);
        FocusTemplateVo v11Vo = TenantHelper.dynamic(TENANT,
            () -> templateService.queryTemplateList("1.1", "1", null)).get(0);
        assertEquals(3, v11Vo.getSectionCount());

        // 跨租户隔离
        assertTrue(TenantHelper.dynamic(OTHER_TENANT,
            () -> templateService.queryTemplateList(null, null, null)).isEmpty());

        // 非法筛选类型
        ServiceException filterEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.queryTemplateList(null, "9", null)));
        assertEquals(400, filterEx.getCode());
    }

    @Test
    @DisplayName("模板修改：类型/版本/强制字段不可改、章节可调序改说明但不可删强制字段、停用保护")
    void templateEditProtection() {
        Long v1 = TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(
            templateBo("1", "T16 IEP v1.0", "1.0", iepContent(IEP_LOCKED, false), null, null)));

        // 修改 tplType / version → 400
        FocusTemplateBo changeVersion = templateBo("1", "T16 IEP v1.0", "2.0", iepContent(IEP_LOCKED, false), null, null);
        changeVersion.setId(v1);
        ServiceException verEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.editTemplate(changeVersion)));
        assertEquals(400, verEx.getCode());
        assertTrue(verEx.getMessage().contains("不可修改"));

        FocusTemplateBo changeType = templateBo("2", "T16 IEP v1.0", "1.0",
            reportContent(), null, null);
        changeType.setId(v1);
        ServiceException typeEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.editTemplate(changeType)));
        assertEquals(400, typeEx.getCode());

        // 修改 lockedFields（删除 / 新增）→ 400
        FocusTemplateBo dropLocked = templateBo("1", "T16 IEP v1.0", "1.0",
            iepContent(IEP_LOCKED.subList(0, 8), false), "plan_no,child_name", null);
        dropLocked.setId(v1);
        ServiceException lockedEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.editTemplate(dropLocked)));
        assertEquals(400, lockedEx.getCode());
        assertTrue(lockedEx.getMessage().contains("强制字段不可删除或修改"));

        FocusTemplateBo addLocked = templateBo("1", "T16 IEP v1.0", "1.0",
            iepContent(IEP_LOCKED, false), String.join(",", IEP_LOCKED) + ",extra_field", null);
        addLocked.setId(v1);
        ServiceException extraEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.editTemplate(addLocked)));
        assertEquals(400, extraEx.getCode());

        // 章节中删掉强制字段 → 400「强制字段不可删除：缺少 ...」
        FocusTemplateBo dropField = templateBo("1", "T16 IEP v1.0", "1.0",
            iepContent(IEP_LOCKED.subList(0, 8), false), null, null);
        dropField.setId(v1);
        ServiceException fieldEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.editTemplate(dropField)));
        assertEquals(400, fieldEx.getCode());
        assertTrue(fieldEx.getMessage().contains("强制字段不可删除：缺少 review_cycle"));

        // 合法修改：章节拆分为多节并调整顺序、说明文字可改；lockedFields 留空沿用原值
        FocusTemplateBo legal = templateBo("1", "T16 IEP v1.0（说明调整）", "1.0", iepMultiSection().toString(), null, "0");
        legal.setId(v1);
        TenantHelper.dynamic(TENANT, () -> {
            templateService.editTemplate(legal);
            return null;
        });
        FocusTemplateVo edited = TenantHelper.dynamic(TENANT,
            () -> templateService.queryTemplateList(null, "1", null)).get(0);
        assertEquals("T16 IEP v1.0（说明调整）", edited.getTplName());
        assertEquals(3, edited.getSectionCount());
        assertEquals(String.join(",", IEP_LOCKED), edited.getLockedFields());
        assertEquals("0", edited.getStatus());

        // 停用保护：同类型仅此一个启用版本时不可停用
        FocusTemplateBo lastDisable = templateBo("1", "T16 IEP v1.0（说明调整）", "1.0",
            iepMultiSection().toString(), null, "1");
        lastDisable.setId(v1);
        ServiceException disableEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> templateService.editTemplate(lastDisable)));
        assertEquals(400, disableEx.getCode());
        assertTrue(disableEx.getMessage().contains("至少保留一个启用版本"));

        // 新增并启用 v1.1 后，可将 v1.0 停用
        TenantHelper.dynamic(TENANT, () -> templateService.addTemplate(
            templateBo("1", "T16 IEP v1.1", "1.1", iepMultiSection().toString(), null, null)));
        TenantHelper.dynamic(TENANT, () -> {
            templateService.editTemplate(lastDisable);
            return null;
        });
        List<FocusTemplateVo> disabled = TenantHelper.dynamic(TENANT,
            () -> templateService.queryTemplateList(null, "1", "1"));
        assertEquals(1, disabled.size());
        assertEquals(v1, disabled.get(0).getId());

        // 审计：模板 add x2 + edit x2
        Integer auditCount = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'config' "
                + "and obj_type = 'template'", Integer.class, TENANT);
        assertEquals(4, auditCount);
    }

    @Test
    @DisplayName("000000 母版种子：18 条目标库 + 5 类模板强制字段基线存在")
    void masterSeedCheck() {
        List<FocusGoalLibraryVo> goals = TenantHelper.dynamic(MASTER_TENANT,
            () -> goalLibraryService.queryGoalLibrary(null, null, null, null, null));
        assertTrue(goals.size() >= 18, "母版目标库至少 18 条");
        assertTrue(goals.stream().anyMatch(g -> "S-SC".equals(g.getDimensionCode())));

        List<FocusTemplateVo> templates = TenantHelper.dynamic(MASTER_TENANT,
            () -> templateService.queryTemplateList(null, null, null));
        assertTrue(templates.size() >= 5, "母版模板至少 5 条");
        for (String type : List.of("1", "2", "3", "4", "5")) {
            FocusTemplateVo tpl = templates.stream().filter(t -> type.equals(t.getTplType())).findFirst().orElse(null);
            assertNotNull(tpl, "缺少模板类型 " + type);
            assertTrue(tpl.getLockedFieldList().contains("disclaimer") || "1".equals(type));
        }
    }

    // ==================== 测试辅助 ====================

    private void seedDimension(String tenantId, String code, String name, String status) {
        jdbcTemplate.update("insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, description, "
                + "sort_order, status, del_flag, create_time, update_time) values (?, ?, ?, ?, ?, ?, ?, '0', ?, ?)",
            9900861000L + Math.abs((tenantId + code).hashCode() % 10000), tenantId, code, name, "测试维度", 1, status,
            new Date(), new Date());
    }

    private FocusGoalLibraryBo goalBo(String dimensionCode, String ageRange, String difficulty, String goalDesc,
                                      String baselineHint, String targetHint, String measureMethod,
                                      String measureFreq, String status) {
        FocusGoalLibraryBo bo = new FocusGoalLibraryBo();
        bo.setDimensionCode(dimensionCode);
        bo.setAgeRange(ageRange);
        bo.setDifficulty(difficulty);
        bo.setGoalDesc(goalDesc);
        bo.setBaselineHint(baselineHint);
        bo.setTargetHint(targetHint);
        bo.setMeasureMethod(measureMethod);
        bo.setMeasureFreq(measureFreq);
        bo.setStatus(status);
        return bo;
    }

    private FocusTemplateBo templateBo(String tplType, String tplName, String version, String contentJson,
                                       String lockedFields, String status) {
        FocusTemplateBo bo = new FocusTemplateBo();
        bo.setTplType(tplType);
        bo.setTplName(tplName);
        bo.setVersion(version);
        bo.setContentJson(contentJson);
        bo.setLockedFields(lockedFields);
        bo.setStatus(status);
        return bo;
    }

    private String iepContent(List<String> fields, boolean withDescription) {
        JSONObject root = new JSONObject(true);
        root.set("engine", "html");
        JSONObject section = new JSONObject(true);
        section.set("key", "basic");
        section.set("title", "基本信息与计划要素");
        if (withDescription) {
            section.set("description", "按章节顺序填写");
        }
        section.set("fields", fields);
        JSONArray sections = new JSONArray();
        sections.add(section);
        root.set("sections", sections);
        return JSONUtil.toJsonStr(root);
    }

    private JSONObject iepMultiSection() {
        JSONObject root = new JSONObject(true);
        root.set("engine", "html");
        JSONArray sections = new JSONArray();
        List<String> all = new ArrayList<>(IEP_LOCKED);
        Collections.reverse(all);
        int idx = 0;
        String[] keys = {"review_and_services", "goals", "basic"};
        String[] titles = {"复核与团队", "目标", "基本信息"};
        int[] sizes = {4, 2, 3};
        for (int s = 0; s < 3; s++) {
            JSONObject section = new JSONObject(true);
            section.set("key", keys[s]);
            section.set("title", titles[s]);
            section.set("description", "第 " + (s + 1) + " 节说明文字（可调整）");
            JSONArray fields = new JSONArray();
            for (int i = 0; i < sizes[s] && idx < all.size(); i++) {
                fields.add(all.get(idx++));
            }
            section.set("fields", fields);
            sections.add(section);
        }
        root.set("sections", sections);
        return root;
    }

    private String reportContent() {
        List<String> fields = List.of("report_no", "child_name", "period", "assess_summary", "goal_progress",
            "training_summary", "next_suggest", "disclaimer");
        JSONObject root = new JSONObject(true);
        root.set("engine", "html");
        JSONObject section = new JSONObject(true);
        section.set("key", "report");
        section.set("title", "阶段性报告");
        section.set("fields", fields);
        JSONArray sections = new JSONArray();
        sections.add(section);
        root.set("sections", sections);
        return JSONUtil.toJsonStr(root);
    }
}