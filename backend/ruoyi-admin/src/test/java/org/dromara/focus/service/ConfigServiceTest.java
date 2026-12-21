package org.dromara.focus.service;

import cn.hutool.json.JSONUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.domain.bo.FocusAssessTaskBo;
import org.dromara.focus.domain.bo.FocusDimensionBo;
import org.dromara.focus.domain.bo.FocusThresholdVersionBo;
import org.dromara.focus.domain.vo.FocusAssessTaskVo;
import org.dromara.focus.domain.vo.FocusDimensionVo;
import org.dromara.focus.domain.vo.FocusThresholdVersionVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 评估配置中心服务验证（T10 / F12.1 / F12.2）。
 *
 * <p>使用独立测试租户 990041（隔离对照 990042），覆盖维度与任务新增 / 修改、被评估引用任务
 * 不可修改只能新建版本、阈值版本新建 / 校准（幂等）、跨租户隔离，以及 000000 母版种子核对。</p>
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
@DisplayName("ConfigService 评估配置中心")
class ConfigServiceTest {

    private static final String TENANT = "990041";
    private static final String OTHER_TENANT = "990042";
    private static final String MASTER_TENANT = "000000";

    @Autowired
    private IFocusConfigService configService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_assessment_item where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_assess_task where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_dimension where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_threshold_version where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
        jdbcTemplate.update("delete from focus_audit_log where tenant_id in (?, ?)", TENANT, OTHER_TENANT);
    }

    @Test
    @DisplayName("维度与任务配置树：新增 / 修改 / 重码校验；默认排序与状态")
    void dimensionAndTaskMaintenance() {
        FocusDimensionBo dimBo = new FocusDimensionBo();
        dimBo.setDimensionCode("T10-DIM");
        dimBo.setDimensionName("T10 测试维度");
        dimBo.setDescription("维度说明");
        Long dimId = TenantHelper.dynamic(TENANT, () -> configService.addDimension(dimBo));
        assertNotNull(dimId);

        FocusAssessTaskBo taskBo = new FocusAssessTaskBo();
        taskBo.setDimensionCode("T10-DIM");
        taskBo.setTaskCode("T10-TASK-01");
        taskBo.setTaskName("T10 测试任务");
        taskBo.setVersion("1.0");
        taskBo.setGuideText("按指导语完成测试");
        taskBo.setResultOptions("1,2,3,4");
        taskBo.setScoreRule("LEVEL");
        taskBo.setWeight(new BigDecimal("12.50"));
        taskBo.setLevelCode("L1");
        Long taskId = TenantHelper.dynamic(TENANT, () -> configService.addTask(taskBo));
        assertNotNull(taskId);

        List<FocusDimensionVo> tree = TenantHelper.dynamic(TENANT, () -> configService.queryDimensionList(null, null));
        FocusDimensionVo dim = tree.stream().filter(d -> "T10-DIM".equals(d.getDimensionCode())).findFirst().orElse(null);
        assertNotNull(dim);
        assertEquals("T10 测试维度", dim.getDimensionName());
        assertEquals("0", dim.getStatus());
        assertEquals(1, dim.getTaskCount());
        assertEquals(1, dim.getSortOrder());
        FocusAssessTaskVo task = dim.getTasks().get(0);
        assertEquals("T10-TASK-01", task.getTaskCode());
        assertEquals("1.0", task.getVersion());
        assertEquals(0, new BigDecimal("12.50").compareTo(task.getWeight()));
        assertEquals(Boolean.FALSE, task.getReferenced());
        assertEquals(1, task.getSortOrder());

        // 关键字与状态筛选
        List<FocusDimensionVo> byTaskKeyword = TenantHelper.dynamic(TENANT, () -> configService.queryDimensionList("测试任务", null));
        assertEquals(1, byTaskKeyword.size());
        List<FocusDimensionVo> disabledOnly = TenantHelper.dynamic(TENANT, () -> configService.queryDimensionList(null, "1"));
        assertTrue(disabledOnly.isEmpty());

        // 修改维度与任务
        dimBo.setId(dimId);
        dimBo.setDimensionName("T10 测试维度（已修改）");
        TenantHelper.dynamic(TENANT, () -> {
            configService.editDimension(dimBo);
            return null;
        });
        taskBo.setId(taskId);
        taskBo.setTaskName("T10 测试任务（已修改）");
        taskBo.setWeight(new BigDecimal("15.00"));
        TenantHelper.dynamic(TENANT, () -> {
            configService.editTask(taskBo);
            return null;
        });
        FocusDimensionVo updated = TenantHelper.dynamic(TENANT, () -> configService.queryDimensionList(null, null))
            .stream().filter(d -> "T10-DIM".equals(d.getDimensionCode())).findFirst().orElse(null);
        assertNotNull(updated);
        assertEquals("T10 测试维度（已修改）", updated.getDimensionName());
        assertEquals("T10 测试任务（已修改）", updated.getTasks().get(0).getTaskName());
        assertEquals(0, new BigDecimal("15.00").compareTo(updated.getTasks().get(0).getWeight()));

        // 维度编码 / 任务编码+版本唯一
        FocusDimensionBo dupDim = new FocusDimensionBo();
        dupDim.setDimensionCode("T10-DIM");
        dupDim.setDimensionName("重复维度");
        ServiceException dupDimEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> configService.addDimension(dupDim)));
        assertEquals(400, dupDimEx.getCode());
        assertTrue(dupDimEx.getMessage().contains("维度编码已存在"));

        FocusAssessTaskBo dupTask = new FocusAssessTaskBo();
        dupTask.setDimensionCode("T10-DIM");
        dupTask.setTaskCode("T10-TASK-01");
        dupTask.setTaskName("重复任务");
        dupTask.setVersion("1.0");
        ServiceException dupTaskEx = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> configService.addTask(dupTask)));
        assertEquals(400, dupTaskEx.getCode());
        assertTrue(dupTaskEx.getMessage().contains("任务编码与版本已存在"));

        // 修改维度状态为停用：按状态筛选只返回停用维度；再恢复
        dimBo.setStatus("1");
        TenantHelper.dynamic(TENANT, () -> {
            configService.editDimension(dimBo);
            return null;
        });
        List<FocusDimensionVo> disabled = TenantHelper.dynamic(TENANT, () -> configService.queryDimensionList(null, "1"));
        assertEquals(1, disabled.size());
        assertEquals("T10-DIM", disabled.get(0).getDimensionCode());

        // 审计记录：维度新增 + 2 次修改、任务新增/修改
        Integer auditCount = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'config'", Integer.class, TENANT);
        assertEquals(5, auditCount);
    }

    @Test
    @DisplayName("被引用任务不可修改（40904），只能同编码 + 新版本；未引用新版本可修改")
    void referencedTaskProtectionAndNewVersion() {
        FocusDimensionBo dimBo = new FocusDimensionBo();
        dimBo.setDimensionCode("T10-REF");
        dimBo.setDimensionName("引用保护维度");
        TenantHelper.dynamic(TENANT, () -> configService.addDimension(dimBo));

        FocusAssessTaskBo v1 = new FocusAssessTaskBo();
        v1.setDimensionCode("T10-REF");
        v1.setTaskCode("T10-REF-01");
        v1.setTaskName("引用任务 v1.0");
        v1.setVersion("1.0");
        Long v1Id = TenantHelper.dynamic(TENANT, () -> configService.addTask(v1));

        jdbcTemplate.update("insert into focus_assessment_item (id, tenant_id, assessment_id, dimension_code, task_id, "
                + "task_version, item_key, item_name, result_level, prompt_level, data_source, create_time) "
                + "values (?, ?, ?, 'T10-REF', ?, '1.0', 'T10-REF-01:001', '测试表现项', '1', '0', '2', now())",
            9900418001L, TENANT, 9900419001L, v1Id);

        FocusDimensionVo tree = TenantHelper.dynamic(TENANT, () -> configService.queryDimensionList("T10-REF", null)).get(0);
        assertEquals(1, tree.getTasks().size());
        assertEquals(Boolean.TRUE, tree.getTasks().get(0).getReferenced());

        FocusAssessTaskBo editV1 = new FocusAssessTaskBo();
        editV1.setId(v1Id);
        editV1.setDimensionCode("T10-REF");
        editV1.setTaskCode("T10-REF-01");
        editV1.setTaskName("直接改 v1.0");
        editV1.setVersion("1.0");
        ServiceException blocked = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> configService.editTask(editV1)));
        assertEquals(40904, blocked.getCode());
        assertTrue(blocked.getMessage().contains("已被评估引用，不可修改，请新建版本"));

        FocusAssessTaskBo v2 = new FocusAssessTaskBo();
        v2.setDimensionCode("T10-REF");
        v2.setTaskCode("T10-REF-01");
        v2.setTaskName("引用任务 v1.1");
        v2.setVersion("1.1");
        v2.setGuideText("新版本指导语");
        Long v2Id = TenantHelper.dynamic(TENANT, () -> configService.addTask(v2));
        assertNotNull(v2Id);
        assertFalse(v1Id.equals(v2Id));

        List<FocusAssessTaskVo> tasks = TenantHelper.dynamic(TENANT, () -> configService.queryDimensionList(null, null))
            .stream().filter(d -> "T10-REF".equals(d.getDimensionCode())).findFirst().orElseThrow().getTasks();
        assertEquals(2, tasks.size());
        assertEquals("1.0", tasks.get(0).getVersion());
        assertEquals(Boolean.TRUE, tasks.get(0).getReferenced());
        assertEquals("1.1", tasks.get(1).getVersion());
        assertEquals(Boolean.FALSE, tasks.get(1).getReferenced());

        // 新版本未引用，可修改；但任务编码/版本不可改
        v2.setId(v2Id);
        v2.setTaskName("引用任务 v1.1（已修改）");
        TenantHelper.dynamic(TENANT, () -> {
            configService.editTask(v2);
            return null;
        });
        FocusAssessTaskVo v2Vo = TenantHelper.dynamic(TENANT, () -> configService.queryDimensionList(null, null))
            .stream().filter(d -> "T10-REF".equals(d.getDimensionCode())).findFirst().orElseThrow()
            .getTasks().stream().filter(t -> "1.1".equals(t.getVersion())).findFirst().orElseThrow();
        assertEquals("引用任务 v1.1（已修改）", v2Vo.getTaskName());

        FocusAssessTaskBo changeVersion = new FocusAssessTaskBo();
        changeVersion.setId(v2Id);
        changeVersion.setDimensionCode("T10-REF");
        changeVersion.setTaskCode("T10-REF-01");
        changeVersion.setTaskName("引用任务 v1.1（已修改）");
        changeVersion.setVersion("1.2");
        ServiceException immutable = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> configService.editTask(changeVersion)));
        assertEquals(400, immutable.getCode());
        assertTrue(immutable.getMessage().contains("任务编码与版本创建后不可修改"));

        // 跨租户不可见、不可改
        assertTrue(TenantHelper.dynamic(OTHER_TENANT, () -> configService.queryDimensionList(null, null)).isEmpty());
        ServiceException crossTenant = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(OTHER_TENANT, () -> configService.editTask(v2)));
        assertEquals(404, crossTenant.getCode());
    }

    @Test
    @DisplayName("阈值版本：新建默认未校准、JSON 校验、校准幂等并同步 rules_json.calibrated；跨租户隔离")
    void thresholdVersionAndCalibration() {
        FocusThresholdVersionBo bo = new FocusThresholdVersionBo();
        bo.setVersionCode("T10-THR-1");
        bo.setVersionName("T10 阈值版本");
        bo.setRulesJson("{\"bands\":[{\"name\":\"需支持\",\"max\":40}],\"weights\":{\"S-SC\":10}}");
        Long id = TenantHelper.dynamic(TENANT, () -> configService.addThreshold(bo));
        assertNotNull(id);

        List<FocusThresholdVersionVo> list = TenantHelper.dynamic(TENANT, () -> configService.queryThresholdList());
        assertEquals(1, list.size());
        FocusThresholdVersionVo created = list.get(0);
        assertEquals("T10-THR-1", created.getVersionCode());
        assertEquals("0", created.getCalibrated());
        assertEquals("0", created.getStatus());
        assertFalse(JSONUtil.parseObj(created.getRulesJson()).getBool("calibrated"));

        // 重码与非法 JSON
        ServiceException dup = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> configService.addThreshold(bo)));
        assertEquals(400, dup.getCode());
        FocusThresholdVersionBo badJson = new FocusThresholdVersionBo();
        badJson.setVersionCode("T10-THR-BAD");
        badJson.setRulesJson("[1,2,3]");
        ServiceException bad = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(TENANT, () -> configService.addThreshold(badJson)));
        assertEquals(400, bad.getCode());
        assertTrue(bad.getMessage().contains("JSON 对象"));

        // 校准并同步 rules_json.calibrated=true；重复校准幂等
        TenantHelper.dynamic(TENANT, () -> {
            configService.calibrateThreshold(id);
            return null;
        });
        FocusThresholdVersionVo calibrated = TenantHelper.dynamic(TENANT, () -> configService.queryThresholdList()).get(0);
        assertEquals("1", calibrated.getCalibrated());
        assertTrue(JSONUtil.parseObj(calibrated.getRulesJson()).getBool("calibrated"));
        TenantHelper.dynamic(TENANT, () -> {
            configService.calibrateThreshold(id);
            return null;
        });
        Integer calibrateAudits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'config' and action = 'calibrate'",
            Integer.class, TENANT);
        assertEquals(1, calibrateAudits);
        Integer addAudits = jdbcTemplate.queryForObject(
            "select count(*) from focus_audit_log where tenant_id = ? and module = 'config' and action = 'add' "
                + "and obj_type = 'threshold_version'", Integer.class, TENANT);
        assertEquals(1, addAudits);

        // 跨租户不可见、不可校准
        assertTrue(TenantHelper.dynamic(OTHER_TENANT, () -> configService.queryThresholdList()).isEmpty());
        ServiceException crossTenant = assertThrows(ServiceException.class,
            () -> TenantHelper.dynamic(OTHER_TENANT, () -> {
                configService.calibrateThreshold(9900419999L);
                return null;
            }));
        assertEquals(404, crossTenant.getCode());
    }

    @Test
    @DisplayName("母版种子核对：000000 与租户 919652 的维度/任务/阈值/关卡/目标库/模板数量")
    void masterSeedVerification() {
        assertEquals(9, count("focus_dimension", MASTER_TENANT));
        assertEquals(9, count("focus_assess_task", MASTER_TENANT));
        assertEquals(1, count("focus_threshold_version", MASTER_TENANT));
        assertEquals(4, count("focus_level", MASTER_TENANT));
        assertEquals(18, count("focus_goal_library", MASTER_TENANT));
        assertEquals(5, count("focus_template", MASTER_TENANT));

        assertEquals(9, count("focus_dimension", "919652"));
        assertEquals(9, count("focus_assess_task", "919652"));
        assertEquals(1, count("focus_threshold_version", "919652"));
        assertEquals(4, count("focus_level", "919652"));
        assertEquals(18, count("focus_goal_library", "919652"));
        assertEquals(5, count("focus_template", "919652"));

        List<String> dimCodes = jdbcTemplate.queryForList(
            "select dimension_code from focus_dimension where tenant_id = ? order by sort_order", String.class, MASTER_TENANT);
        assertEquals(List.of("S-SC", "S-CO", "S-PR", "S-TC", "S-SP", "P-EY", "P-TN", "P-EM", "P-SI"), dimCodes);
        Integer oneTaskPerDim = jdbcTemplate.queryForObject(
            "select count(*) from (select dimension_code from focus_assess_task where tenant_id = ? "
                + "group by dimension_code having count(*) = 1) t", Integer.class, MASTER_TENANT);
        assertEquals(9, oneTaskPerDim);
        String calibrated = jdbcTemplate.queryForObject(
            "select calibrated from focus_threshold_version where tenant_id = ? order by id limit 1", String.class,
            MASTER_TENANT);
        assertEquals("0", calibrated);
    }

    private Integer count(String table, String tenantId) {
        return jdbcTemplate.queryForObject("select count(*) from " + table + " where tenant_id = ?",
            Integer.class, tenantId);
    }
}