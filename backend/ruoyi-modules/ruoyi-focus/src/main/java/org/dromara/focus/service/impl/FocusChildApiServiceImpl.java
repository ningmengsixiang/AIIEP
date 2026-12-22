package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusAssessTask;
import org.dromara.focus.domain.FocusAssessment;
import org.dromara.focus.domain.FocusAssessmentItem;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.bo.FocusAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusChildAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusChildSessionSyncBo;
import org.dromara.focus.domain.bo.FocusSessionAbortBo;
import org.dromara.focus.domain.bo.FocusSessionFinishBo;
import org.dromara.focus.domain.bo.FocusSessionStartBo;
import org.dromara.focus.domain.service.ChildScopeService;
import org.dromara.focus.domain.service.ConsentGuard;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusChildAssessDetailVo;
import org.dromara.focus.domain.vo.FocusChildAssessRecordVo;
import org.dromara.focus.domain.vo.FocusChildMeVo;
import org.dromara.focus.domain.vo.FocusChildOperatorVo;
import org.dromara.focus.domain.vo.FocusChildTaskItemVo;
import org.dromara.focus.domain.vo.FocusChildTaskVo;
import org.dromara.focus.domain.vo.FocusChildTasksVo;
import org.dromara.focus.domain.vo.FocusChildTrainDetailVo;
import org.dromara.focus.domain.vo.FocusSessionSyncResultVo;
import org.dromara.focus.domain.vo.FocusSessionVo;
import org.dromara.focus.mapper.FocusAssessTaskMapper;
import org.dromara.focus.mapper.FocusAssessmentItemMapper;
import org.dromara.focus.mapper.FocusAssessmentMapper;
import org.dromara.focus.mapper.FocusChildMapper;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.service.IFocusAssessmentService;
import org.dromara.focus.service.IFocusChildApiService;
import org.dromara.focus.service.IFocusTrainingSessionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 儿童端接口服务实现（F3.11 / F6.9 / R18，T13）
 *
 * <p>关键约束：只允许当前登录操作人作为 {@code focus_child_member} 负责儿童的已安排评估；
 * 不使用管理员全量数据范围，管理员未登记负责关系同样拒绝（R18）。
 * 任务列表只返回当前租户、儿童在训、同意有效（bit 1）且状态 0/1 的评估；
 * 详情与录入再次校验负责关系与 ConsentGuard。写操作复用评估服务 {@code recordItem}，
 * 表现项键固定为 {@code child:{taskId}}，来源固定为专业观察（2），不覆盖管理端其他表现项。</p>
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class FocusChildApiServiceImpl implements IFocusChildApiService {

    private static final int ASSESS_ESTIMATE_MINUTES = 15;
    private static final int IDLE_LOGOUT_MINUTES = 10;
    private static final Map<String, String> ASSESS_TYPE_LABELS = Map.of(
        "1", "基线评估", "2", "阶段评估", "3", "复评");

    private final FocusAssessmentMapper assessmentMapper;
    private final FocusAssessmentItemMapper itemMapper;
    private final FocusChildMapper childMapper;
    private final FocusDimensionMapper dimensionMapper;
    private final FocusAssessTaskMapper taskMapper;
    private final ChildScopeService scopeService;
    private final ConsentGuard consentGuard;
    private final IFocusAssessmentService assessmentService;
    private final IFocusTrainingSessionService trainingSessionService;
    private final JdbcTemplate jdbcTemplate;

    /** 儿童端功能开关（默认开启；平台母版租户 000000 始终关闭） */
    @Value("${focus.child.enabled:true}")
    private boolean childEnabled;

    // ==================== 会话 ====================

    @Override
    public FocusChildMeVo me() {
        String tenantId = tenantId();
        Long userId = currentUserId();
        FocusChildMeVo vo = new FocusChildMeVo();
        vo.setOperator(operatorVo(tenantId, userId));
        vo.setTenantId(tenantId);
        vo.setTenantName(tenantName(tenantId));
        vo.setChildEnabled(isChildEnabled(tenantId));
        vo.setIdleLogoutMinutes(IDLE_LOGOUT_MINUTES);
        return vo;
    }

    // ==================== 任务列表 ====================

    @Override
    public FocusChildTasksVo tasks() {
        String tenantId = tenantId();
        requireEnabled(tenantId);
        Long userId = currentUserId();
        String sql = "select a.id, a.child_id, c.name child_name, a.assess_type, a.status, a.assess_date "
            + "from focus_assessment a "
            + "join focus_child c on c.id = a.child_id and c.tenant_id = a.tenant_id "
            + "  and c.del_flag = '0' and c.status = '1' "
            + "join focus_child_member m on m.child_id = a.child_id and m.tenant_id = a.tenant_id "
            + "  and m.del_flag = '0' and m.user_id = ? "
            + "where a.tenant_id = ? and a.del_flag = '0' and a.status in ('0', '1') "
            + "  and exists (select 1 from focus_consent_record r "
            + "    where r.tenant_id = a.tenant_id and r.child_id = a.child_id and r.del_flag = '0' "
            + "      and r.status = '1' and r.expire_date >= curdate() and (r.scope & 1) = 1) "
            + "order by a.assess_date asc, a.id asc";
        List<FocusChildTaskVo> tasks = new ArrayList<>(
            jdbcTemplate.query(sql, (rs, rowNum) -> toTaskVo(rs), userId, tenantId));
        tasks.addAll(loadTrainTasks(tenantId, userId));
        FocusChildTasksVo vo = new FocusChildTasksVo();
        vo.setOperator(operatorVo(tenantId, userId));
        vo.setTasks(tasks);
        return vo;
    }

    /**
     * 生效训练计划项任务（T18）：同儿童合并展示，只返回负责儿童、在训、同意有效（bit 1）、
     * 计划当前版本且 3已生效/4执行中、计划项生效且 change_flag=0、关卡上架的数据。
     */
    private List<FocusChildTaskVo> loadTrainTasks(String tenantId, Long userId) {
        String sql = "select tp.id plan_item_id, tp.child_id, c.name child_name, tp.goal_id, tp.activity_desc, "
            + "tp.minutes, l.level_code, l.level_name, g.goal_desc "
            + "from focus_training_plan tp "
            + "join focus_iep_plan p on p.id = tp.plan_id and p.tenant_id = tp.tenant_id "
            + "  and p.del_flag = '0' and p.is_current = '1' and p.status in ('3', '4') "
            + "join focus_child c on c.id = tp.child_id and c.tenant_id = tp.tenant_id "
            + "  and c.del_flag = '0' and c.status = '1' "
            + "join focus_level l on l.id = tp.level_id and l.tenant_id = tp.tenant_id "
            + "  and l.del_flag = '0' and l.status = '1' "
            + "left join focus_iep_goal g on g.id = tp.goal_id and g.tenant_id = tp.tenant_id and g.del_flag = '0' "
            + "where tp.tenant_id = ? and tp.del_flag = '0' and tp.status = '1' and tp.change_flag = '0' "
            + "  and exists (select 1 from focus_child_member m where m.tenant_id = tp.tenant_id "
            + "    and m.child_id = tp.child_id and m.user_id = ? and m.del_flag = '0') "
            + "  and exists (select 1 from focus_consent_record r where r.tenant_id = tp.tenant_id "
            + "    and r.child_id = tp.child_id and r.del_flag = '0' and r.status = '1' "
            + "    and r.expire_date >= curdate() and (r.scope & 1) = 1) "
            + "order by tp.child_id asc, tp.id asc";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            FocusChildTaskVo vo = new FocusChildTaskVo();
            vo.setTaskType("train");
            long planItemId = rs.getLong("plan_item_id");
            vo.setId(planItemId);
            vo.setPlanItemId(planItemId);
            vo.setChildId(rs.getLong("child_id"));
            vo.setChildName(rs.getString("child_name"));
            String levelName = rs.getString("level_name");
            vo.setTitle(StrUtil.blankToDefault(levelName, "训练任务"));
            vo.setLevelName(levelName);
            vo.setLevelCode(rs.getString("level_code"));
            vo.setMinutes(rs.getInt("minutes"));
            long goalId = rs.getLong("goal_id");
            vo.setGoalDesc(goalId > 0 ? rs.getString("goal_desc") : null);
            vo.setActivityDesc(rs.getString("activity_desc"));
            return vo;
        }, tenantId, userId);
    }

    // ==================== 评估详情 ====================

    @Override
    public FocusChildAssessDetailVo assessDetail(Long id) {
        String tenantId = tenantId();
        requireEnabled(tenantId);
        FocusAssessment assessment = requireAssessment(id);
        FocusChild child = requireResponsibleChild(assessment.getChildId());
        assertExecutableStatus(assessment);
        consentGuard.check(child.getId(), FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);

        FocusChildAssessDetailVo vo = new FocusChildAssessDetailVo();
        vo.setId(assessment.getId());
        vo.setAssessmentNo(assessment.getAssessmentNo());
        vo.setChildId(child.getId());
        vo.setChildName(child.getName());
        vo.setAssessType(assessment.getAssessType());
        vo.setTitle(assessTitle(assessment.getAssessType()));
        vo.setStatus(assessment.getStatus());
        vo.setAssessDate(assessment.getAssessDate());
        vo.setMinutes(ASSESS_ESTIMATE_MINUTES);
        vo.setTotalTasks(0);
        vo.setRecordedTasks(0);

        List<FocusDimension> dimensions = dimensionMapper.selectList(Wrappers.<FocusDimension>lambdaQuery()
            .eq(FocusDimension::getTenantId, tenantId)
            .orderByAsc(FocusDimension::getSortOrder)
            .orderByAsc(FocusDimension::getId));
        Map<String, FocusDimension> dimByCode = new LinkedHashMap<>();
        for (FocusDimension dim : dimensions) {
            if (!"1".equals(dim.getStatus())) {
                dimByCode.put(dim.getDimensionCode(), dim);
            }
        }
        List<FocusAssessTask> tasks = taskMapper.selectList(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getTenantId, tenantId)
            .orderByAsc(FocusAssessTask::getSortOrder)
            .orderByAsc(FocusAssessTask::getId));
        List<FocusChildTaskItemVo> taskItems = new ArrayList<>();
        Set<Long> activeTaskIds = new HashSet<>();
        for (FocusAssessTask task : tasks) {
            if ("1".equals(task.getStatus())) {
                continue;
            }
            FocusDimension dim = dimByCode.get(task.getDimensionCode());
            if (dim == null && hasDisabledDimension(dimensions, task.getDimensionCode())) {
                continue;
            }
            FocusChildTaskItemVo item = new FocusChildTaskItemVo();
            item.setTaskId(task.getId());
            item.setDimensionCode(task.getDimensionCode());
            item.setDimensionName(dim == null ? task.getDimensionCode() : dim.getDimensionName());
            item.setTaskCode(task.getTaskCode());
            item.setTaskName(task.getTaskName());
            item.setGuideText(task.getGuideText());
            item.setResultOptions(task.getResultOptions());
            taskItems.add(item);
            activeTaskIds.add(task.getId());
        }

        List<FocusAssessmentItem> items = itemMapper.selectList(Wrappers.<FocusAssessmentItem>lambdaQuery()
            .eq(FocusAssessmentItem::getAssessmentId, assessment.getId())
            .eq(FocusAssessmentItem::getTenantId, tenantId)
            .orderByAsc(FocusAssessmentItem::getId));
        List<FocusChildAssessRecordVo> records = new ArrayList<>();
        Set<Long> recordedTaskIds = new HashSet<>();
        for (FocusAssessmentItem item : items) {
            if (!activeTaskIds.contains(item.getTaskId())) {
                continue;
            }
            FocusChildAssessRecordVo record = new FocusChildAssessRecordVo();
            record.setId(item.getId());
            record.setTaskId(item.getTaskId());
            record.setItemKey(item.getItemKey());
            record.setItemName(item.getItemName());
            record.setResultLevel(item.getResultLevel());
            record.setPromptLevel(item.getPromptLevel());
            record.setReactionMs(item.getReactionMs());
            record.setRounds(item.getRounds());
            record.setScore(item.getScore());
            record.setRecorderId(item.getRecorderId());
            record.setRecordTime(item.getRecordTime());
            record.setRemark(item.getRemark());
            records.add(record);
            recordedTaskIds.add(item.getTaskId());
        }
        vo.setTasks(taskItems);
        vo.setRecords(records);
        vo.setTotalTasks(taskItems.size());
        vo.setRecordedTasks(recordedTaskIds.size());
        return vo;
    }

    // ==================== 记录表现 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FocusAssessmentItemVo recordItem(Long id, FocusChildAssessmentItemBo bo) {
        String tenantId = tenantId();
        requireEnabled(tenantId);
        FocusAssessment assessment = requireAssessment(id);
        FocusChild child = requireResponsibleChild(assessment.getChildId());
        if (!FocusConstants.ASSESS_STATUS_IN_PROGRESS.equals(assessment.getStatus())) {
            throw new ServiceException("仅「进行中」评估可录入或修改明细", 40904);
        }
        consentGuard.check(child.getId(), FocusConstants.CONSENT_SCOPE_ASSESS_TRAIN);
        FocusAssessTask task = taskMapper.selectOne(Wrappers.<FocusAssessTask>lambdaQuery()
            .eq(FocusAssessTask::getId, bo.getTaskId())
            .eq(FocusAssessTask::getTenantId, tenantId));
        if (task == null) {
            throw new ServiceException("评估任务不存在", 404);
        }
        if ("1".equals(task.getStatus())) {
            throw new ServiceException("评估任务已停用，不可录入明细", 400);
        }
        FocusAssessmentItemBo req = new FocusAssessmentItemBo();
        req.setTaskId(task.getId());
        req.setItemKey("child:" + task.getId());
        req.setItemName(StrUtil.subPre(StrUtil.blankToDefault(task.getTaskName(), "评估任务"), 100));
        req.setResultLevel(bo.getResultLevel());
        req.setPromptLevel(StrUtil.blankToDefault(StrUtil.trimToNull(bo.getPromptLevel()), "0"));
        req.setReactionMs(bo.getReactionMs());
        req.setRounds(bo.getRounds() == null ? 1 : bo.getRounds());
        req.setDataSource("2");
        req.setRemark(StrUtil.trimToNull(bo.getRemark()));
        return assessmentService.recordItem(id, req);
    }

    // ==================== 训练任务（T18） ====================

    @Override
    public FocusChildTrainDetailVo trainDetail(Long planItemId) {
        requireEnabled(tenantId());
        return trainingSessionService.childTrainDetail(planItemId);
    }

    @Override
    public FocusSessionVo startSession(FocusSessionStartBo bo) {
        requireEnabled(tenantId());
        return trainingSessionService.childStartSession(bo);
    }

    @Override
    public FocusSessionVo finishSession(String sessionId, FocusSessionFinishBo bo) {
        requireEnabled(tenantId());
        return trainingSessionService.childFinishSession(sessionId, bo);
    }

    @Override
    public FocusSessionVo abortSession(String sessionId, FocusSessionAbortBo bo) {
        requireEnabled(tenantId());
        return trainingSessionService.childAbortSession(sessionId, bo);
    }

    @Override
    public List<FocusSessionSyncResultVo> syncSessions(FocusChildSessionSyncBo bo) {
        requireEnabled(tenantId());
        return trainingSessionService.syncOfflineSessions(bo);
    }

    // ==================== 私有辅助 ====================

    private FocusChildTaskVo toTaskVo(ResultSet rs) throws SQLException {
        FocusChildTaskVo vo = new FocusChildTaskVo();
        vo.setTaskType("assess");
        vo.setId(rs.getLong("id"));
        vo.setChildId(rs.getLong("child_id"));
        vo.setChildName(rs.getString("child_name"));
        vo.setAssessType(rs.getString("assess_type"));
        vo.setTitle(assessTitle(vo.getAssessType()));
        vo.setStatus(rs.getString("status"));
        vo.setAssessDate(rs.getDate("assess_date") == null ? null : rs.getDate("assess_date").toLocalDate());
        vo.setMinutes(ASSESS_ESTIMATE_MINUTES);
        return vo;
    }

    private FocusChildOperatorVo operatorVo(String tenantId, Long userId) {
        FocusChildOperatorVo op = new FocusChildOperatorVo();
        op.setUserId(userId);
        op.setTenantId(tenantId);
        op.setName(operatorName(tenantId, userId));
        return op;
    }

    private String operatorName(String tenantId, Long userId) {
        List<String> names = jdbcTemplate.query(
            "select nick_name, user_name from sys_user where tenant_id = ? and user_id = ? limit 1",
            (rs, rowNum) -> {
                String nick = rs.getString("nick_name");
                return StrUtil.isNotBlank(nick) ? nick : rs.getString("user_name");
            }, tenantId, userId);
        return names.isEmpty() || StrUtil.isBlank(names.get(0)) ? "老师" : names.get(0);
    }

    private String tenantName(String tenantId) {
        List<String> names = jdbcTemplate.query(
            "select org_name from focus_org_profile where tenant_id = ? and del_flag = '0' limit 1",
            (rs, rowNum) -> rs.getString("org_name"), tenantId);
        return names.isEmpty() || StrUtil.isBlank(names.get(0)) ? tenantId : names.get(0);
    }

    private FocusAssessment requireAssessment(Long id) {
        if (id == null) {
            throw new ServiceException("评估ID不能为空", 400);
        }
        FocusAssessment assessment = assessmentMapper.selectById(id);
        if (assessment == null) {
            throw new ServiceException("评估不存在", 404);
        }
        return assessment;
    }

    private FocusChild requireResponsibleChild(Long childId) {
        String tenantId = tenantId();
        Long userId = currentUserId();
        FocusChild child = childMapper.selectById(childId);
        if (child == null) {
            scopeService.recordDenied(childId, "儿童档案不存在或跨租户访问被拒绝");
            throw new ServiceException("儿童档案不存在", 404);
        }
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from focus_child_member where tenant_id = ? and child_id = ? and user_id = ? "
                + "and del_flag = '0'", Integer.class, tenantId, childId, userId);
        if (count == null || count == 0) {
            scopeService.recordDenied(childId, "40303 儿童端仅可访问当前操作人负责儿童");
            throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
        }
        if (!"1".equals(child.getStatus())) {
            throw new ServiceException("仅「在训」儿童可执行儿童端评估", 40904);
        }
        return child;
    }

    private void assertExecutableStatus(FocusAssessment assessment) {
        if (!FocusConstants.ASSESS_STATUS_PENDING.equals(assessment.getStatus())
            && !FocusConstants.ASSESS_STATUS_IN_PROGRESS.equals(assessment.getStatus())) {
            throw new ServiceException("评估任务已结束或不可执行", 40904);
        }
    }

    private boolean hasDisabledDimension(List<FocusDimension> dimensions, String code) {
        for (FocusDimension dim : dimensions) {
            if (StrUtil.equals(code, dim.getDimensionCode())) {
                return "1".equals(dim.getStatus());
            }
        }
        return false;
    }

    private String assessTitle(String assessType) {
        return ASSESS_TYPE_LABELS.getOrDefault(assessType, "评估任务");
    }

    private boolean isChildEnabled(String tenantId) {
        return childEnabled && !FocusConstants.MASTER_TENANT.equals(tenantId);
    }

    private void requireEnabled(String tenantId) {
        if (!isChildEnabled(tenantId)) {
            throw new ServiceException("儿童端未开启", 403);
        }
    }

    private String tenantId() {
        String tenantId = TenantHelper.getTenantId();
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("无法获取当前租户", 400);
        }
        return tenantId;
    }

    private Long currentUserId() {
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            throw new ServiceException("登录状态失效，请重新登录", 401);
        }
        return userId;
    }
}
