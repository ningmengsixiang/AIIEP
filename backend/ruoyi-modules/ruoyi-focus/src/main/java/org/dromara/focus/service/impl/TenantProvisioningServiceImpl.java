package org.dromara.focus.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusConstants;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusAssessTask;
import org.dromara.focus.domain.FocusDimension;
import org.dromara.focus.domain.FocusGoalLibrary;
import org.dromara.focus.domain.FocusLevel;
import org.dromara.focus.domain.FocusOrgProfile;
import org.dromara.focus.domain.FocusSubject;
import org.dromara.focus.domain.FocusTemplate;
import org.dromara.focus.domain.FocusTrainTool;
import org.dromara.focus.domain.FocusThresholdVersion;
import org.dromara.focus.domain.event.TenantInitializedEvent;
import org.dromara.focus.mapper.FocusAssessTaskMapper;
import org.dromara.focus.mapper.FocusDimensionMapper;
import org.dromara.focus.mapper.FocusGoalLibraryMapper;
import org.dromara.focus.mapper.FocusLevelMapper;
import org.dromara.focus.mapper.FocusOrgProfileMapper;
import org.dromara.focus.mapper.FocusTemplateMapper;
import org.dromara.focus.mapper.FocusSubjectMapper;
import org.dromara.focus.mapper.FocusTrainToolMapper;
import org.dromara.focus.mapper.FocusThresholdVersionMapper;
import org.dromara.focus.service.AuditRecorder;
import org.dromara.focus.service.ITenantProvisioningService;
import org.dromara.system.domain.SysDept;
import org.dromara.system.domain.SysRole;
import org.dromara.system.domain.SysRoleMenu;
import org.dromara.system.domain.SysTenant;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysRoleMapper;
import org.dromara.system.mapper.SysRoleMenuMapper;
import org.dromara.system.mapper.SysTenantMapper;
import org.dromara.system.service.ISysTenantService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 租户初始化服务实现（SDD v1.0 T03，七步幂等）
 *
 * @author aiep-focus
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class TenantProvisioningServiceImpl implements ITenantProvisioningService {

    /**
     * 教师 / 康复治疗师基础菜单与按钮（工作台、档案、同意、转介、授权、评估、计划、会议、训练、观察、报告、AI）。
     * 不含 20091 审计日志：按 SDD 第 3 章角色菜单约定，审计查询权限仅机构管理员（租户套餐菜单已含）。
     */
    private static final List<Long> BASE_MENU_IDS = List.of(
        20001L,
        20010L, 20011L, 20012L, 20013L, 20014L, 20015L,
        20020L, 20021L, 20022L, 20023L,
        20030L, 20031L, 20032L, 20033L, 20034L, 20035L,
        20040L, 20041L, 20042L, 20043L, 20044L,
        20050L, 20051L, 20052L,
        20090L, 20092L, 20093L,
        30001L, 30002L, 30003L, 30004L, 30005L, 30006L, 30007L, 30008L, 30009L, 30010L,
        30011L, 30012L, 30013L, 30014L, 30016L, 30017L, 30018L, 30019L, 30020L,
        30022L, 30023L, 30024L, 30025L, 30026L, 30027L, 30028L, 30029L, 30030L, 30031L,
        30033L, 30034L, 30035L, 30036L, 30037L, 30038L, 30039L, 30040L, 30041L, 30042L,
        30043L, 30044L, 30045L, 30046L, 30047L, 30049L, 30050L, 30072L, 30073L
    );

    /** 医师在基础角色之上追加：评估复核、计划审核、阶段评量审核、报告签发 */
    private static final List<Long> DOCTOR_EXTRA_MENU_IDS = List.of(30015L, 30021L, 30032L, 30048L);

    private static final List<String> BUSINESS_ROLE_KEYS = List.of("focus_teacher", "focus_therapist", "focus_doctor");

    /** 2.0 学校租户默认 3 个角色（套餐 3005） */
    private static final List<String> SCHOOL_ROLE_KEYS = List.of(
        "focus_resource_teacher", "focus_class_teacher", "focus_itinerant_teacher");

    /** 资源教师：融合教育全量页面 + 20140–20146 匹配按钮 */
    private static final List<Long> RESOURCE_TEACHER_MENU_IDS = List.of(
        20140L, 20141L, 20142L, 20143L, 20144L, 20145L, 20146L,
        20249L, 20250L, 20251L, 20252L, 20253L, 20254L, 20255L, 20256L,
        20257L, 20258L, 20259L, 20260L, 20261L, 20262L, 20263L, 20264L);

    /** 班主任：课堂快评、策略卡、策略模板、支持工具包 */
    private static final List<Long> CLASS_TEACHER_MENU_IDS = List.of(
        20140L, 20141L, 20142L, 20143L, 20144L,
        20250L, 20251L, 20252L, 20253L, 20254L, 20255L, 20256L, 20257L, 20258L, 20259L);

    /** 巡回指导师：融合教育页面 + 巡回指导记录 */
    private static final List<Long> ITINERANT_TEACHER_MENU_IDS = List.of(
        20140L, 20141L, 20142L, 20143L, 20144L, 20146L,
        20250L, 20251L, 20252L, 20253L, 20254L, 20255L, 20256L, 20257L,
        20258L, 20259L, 20261L, 20262L, 20263L);

    private static final List<String> SUGGESTED_DEPTS = List.of("康复科", "教研组", "资源教室");

    private final FocusOrgProfileMapper orgProfileMapper;
    private final FocusDimensionMapper dimensionMapper;
    private final FocusAssessTaskMapper assessTaskMapper;
    private final FocusThresholdVersionMapper thresholdVersionMapper;
    private final FocusLevelMapper levelMapper;
    private final FocusGoalLibraryMapper goalLibraryMapper;
    private final FocusTemplateMapper templateMapper;
    private final FocusSubjectMapper subjectMapper;
    private final FocusTrainToolMapper toolMapper;
    private final SysTenantMapper tenantMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysDeptMapper deptMapper;
    private final ISysTenantService tenantService;
    private final AuditRecorder auditRecorder;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void provisionByTenantId(String tenantId) {
        SysTenant tenant = tenantMapper.selectOne(new LambdaQueryWrapper<SysTenant>().eq(SysTenant::getTenantId, tenantId));
        if (tenant == null) {
            throw new ServiceException("租户不存在：" + tenantId);
        }
        provision(tenantId, tenant.getPackageId(), tenant.getCompanyName());
    }

    @Override
    public void provision(String tenantId, Long packageId, String orgName) {
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("租户编号不能为空");
        }
        FocusOrgProfile existing = TenantHelper.ignore(() -> orgProfileMapper.selectOne(
            new LambdaQueryWrapper<FocusOrgProfile>().eq(FocusOrgProfile::getTenantId, tenantId)));
        if (existing != null && "1".equals(existing.getInitStatus())) {
            // 已初始化：幂等直接返回
            return;
        }
        Long profileId = existing == null ? null : existing.getId();
        try {
            // ①② 机构资料（init_status=0 初始化中）
            if (existing == null) {
                FocusOrgProfile profile = new FocusOrgProfile();
                profile.setTenantId(tenantId);
                profile.setOrgName(orgName);
                profile.setOrgType(mapOrgType(packageId));
                profile.setLevelCode("0");
                profile.setInitStatus("0");
                profile.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
                TenantHelper.dynamic(tenantId, () -> orgProfileMapper.insert(profile));
                profileId = profile.getId();
            } else {
                FocusOrgProfile upd = new FocusOrgProfile();
                upd.setId(profileId);
                upd.setOrgName(orgName);
                upd.setInitStatus("0");
                TenantHelper.dynamic(tenantId, () -> orgProfileMapper.updateById(upd));
            }
            // ③ 业务角色
            TenantHelper.dynamic(tenantId, () -> ensureBusinessRoles(tenantId, packageId));
            // ④ 建议子部门
            TenantHelper.dynamic(tenantId, () -> ensureSubDepts(tenantId));
            // ⑤ 字典同步（框架方法，幂等）
            tenantService.syncTenantDict();
            // ⑥ 复制 000000 母版配置
            copyMasterConfig(tenantId);
            // ⑦ 置为已初始化
            FocusOrgProfile done = new FocusOrgProfile();
            done.setId(profileId);
            done.setInitStatus("1");
            done.setInitTime(new Date());
            done.setInitMsg("初始化成功");
            TenantHelper.dynamic(tenantId, () -> orgProfileMapper.updateById(done));
            auditRecorder.record(tenantId, "org", "tenant_init", "tenant", tenantId, orgName, null,
                "{\"initStatus\":\"1\"}", "1", null);
            eventPublisher.publishEvent(new TenantInitializedEvent(tenantId));
        } catch (Exception e) {
            log.error("租户初始化失败 tenantId={} orgName={}", tenantId, orgName, e);
            String msg = StrUtil.maxLength(StrUtil.blankToDefault(e.getMessage(), e.getClass().getSimpleName()), 480);
            try {
                if (profileId != null) {
                    FocusOrgProfile fail = new FocusOrgProfile();
                    fail.setId(profileId);
                    fail.setInitStatus("2");
                    fail.setInitMsg(msg);
                    TenantHelper.dynamic(tenantId, () -> orgProfileMapper.updateById(fail));
                }
                auditRecorder.record(tenantId, "org", "tenant_init", "tenant", tenantId, orgName, null, null, "0", msg);
            } catch (Exception ex) {
                log.warn("租户初始化失败状态回写异常 tenantId={}", tenantId, ex);
            }
            throw FocusErrorCode.TENANT_PROVISION_FAILED.exception(msg);
        }
    }

    /** 套餐 → 机构类型：3001 特教学校→1；3002/3003 康复医院/定点机构→3；3004 试点→5；3005 普通学校→6 */
    private String mapOrgType(Long packageId) {
        if (packageId == null) {
            return "5";
        }
        if (packageId == FocusConstants.PACKAGE_SCHOOL) {
            return "1";
        }
        if (packageId == FocusConstants.PACKAGE_HOSPITAL || packageId == FocusConstants.PACKAGE_AGENCY) {
            return "3";
        }
        if (packageId == FocusConstants.PACKAGE_INCLUSIVE_SCHOOL) {
            return "6";
        }
        return "5";
    }

    private void ensureBusinessRoles(String tenantId, Long packageId) {
        List<SysRole> existRoles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
            .eq(SysRole::getTenantId, tenantId)
            .in(SysRole::getRoleKey, BUSINESS_ROLE_KEYS));
        Set<String> existKeys = existRoles.stream().map(SysRole::getRoleKey).collect(Collectors.toSet());
        if (!existKeys.contains("focus_teacher")) {
            createRole(tenantId, "教师", "focus_teacher", 2, BASE_MENU_IDS);
        }
        if (!existKeys.contains("focus_therapist")) {
            createRole(tenantId, "康复治疗师", "focus_therapist", 3, BASE_MENU_IDS);
        }
        if (!existKeys.contains("focus_doctor")) {
            List<Long> doctorMenus = new ArrayList<>(BASE_MENU_IDS);
            doctorMenus.addAll(DOCTOR_EXTRA_MENU_IDS);
            createRole(tenantId, "医师", "focus_doctor", 4, doctorMenus);
        }
        if (packageId != null && packageId == FocusConstants.PACKAGE_INCLUSIVE_SCHOOL) {
            ensureSchoolRoles(tenantId);
        }
    }

    /** 2.0 学校租户（套餐 3005）默认 3 个角色，幂等 */
    private void ensureSchoolRoles(String tenantId) {
        List<SysRole> existRoles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
            .eq(SysRole::getTenantId, tenantId)
            .in(SysRole::getRoleKey, SCHOOL_ROLE_KEYS));
        Set<String> existKeys = existRoles.stream().map(SysRole::getRoleKey).collect(Collectors.toSet());
        if (!existKeys.contains("focus_resource_teacher")) {
            createRole(tenantId, "资源教师", "focus_resource_teacher", 5, RESOURCE_TEACHER_MENU_IDS);
        }
        if (!existKeys.contains("focus_class_teacher")) {
            createRole(tenantId, "班主任", "focus_class_teacher", 6, CLASS_TEACHER_MENU_IDS);
        }
        if (!existKeys.contains("focus_itinerant_teacher")) {
            createRole(tenantId, "巡回指导师", "focus_itinerant_teacher", 7, ITINERANT_TEACHER_MENU_IDS);
        }
    }

    private void createRole(String tenantId, String roleName, String roleKey, int sort, List<Long> menuIds) {
        SysRole role = new SysRole();
        role.setTenantId(tenantId);
        role.setRoleName(roleName);
        role.setRoleKey(roleKey);
        role.setRoleSort(sort);
        role.setDataScope("1");
        role.setMenuCheckStrictly(true);
        role.setDeptCheckStrictly(true);
        role.setStatus("0");
        role.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
        role.setRemark("租户初始化默认业务角色");
        roleMapper.insert(role);
        List<SysRoleMenu> roleMenus = menuIds.stream().map(menuId -> {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(role.getRoleId());
            rm.setMenuId(menuId);
            return rm;
        }).toList();
        roleMenuMapper.insertBatch(roleMenus);
    }

    private void ensureSubDepts(String tenantId) {
        List<SysDept> roots = deptMapper.selectList(new LambdaQueryWrapper<SysDept>()
            .eq(SysDept::getTenantId, tenantId)
            .eq(SysDept::getParentId, 0L));
        if (roots.isEmpty()) {
            return;
        }
        Long rootId = roots.get(0).getDeptId();
        Long subCount = deptMapper.selectCount(new LambdaQueryWrapper<SysDept>()
            .eq(SysDept::getTenantId, tenantId)
            .ne(SysDept::getParentId, 0L));
        if (subCount != null && subCount > 0) {
            return;
        }
        int order = 1;
        for (String deptName : SUGGESTED_DEPTS) {
            SysDept dept = new SysDept();
            dept.setTenantId(tenantId);
            dept.setDeptName(deptName);
            dept.setParentId(rootId);
            dept.setAncestors("0," + rootId);
            dept.setOrderNum(order++);
            dept.setStatus("0");
            dept.setDelFlag(FocusConstants.DEL_FLAG_NORMAL);
            deptMapper.insert(dept);
        }
    }

    private void copyMasterConfig(String tenantId) {
        final String master = FocusConstants.MASTER_TENANT;
        List<FocusDimension> dims = TenantHelper.ignore(() -> dimensionMapper.selectList(
            new LambdaQueryWrapper<FocusDimension>().eq(FocusDimension::getTenantId, master)));
        List<FocusAssessTask> tasks = TenantHelper.ignore(() -> assessTaskMapper.selectList(
            new LambdaQueryWrapper<FocusAssessTask>().eq(FocusAssessTask::getTenantId, master)));
        List<FocusThresholdVersion> thresholds = TenantHelper.ignore(() -> thresholdVersionMapper.selectList(
            new LambdaQueryWrapper<FocusThresholdVersion>().eq(FocusThresholdVersion::getTenantId, master)));
        List<FocusLevel> levels = TenantHelper.ignore(() -> levelMapper.selectList(
            new LambdaQueryWrapper<FocusLevel>().eq(FocusLevel::getTenantId, master)));
        List<FocusGoalLibrary> goals = TenantHelper.ignore(() -> goalLibraryMapper.selectList(
            new LambdaQueryWrapper<FocusGoalLibrary>().eq(FocusGoalLibrary::getTenantId, master)));
        List<FocusTemplate> templates = TenantHelper.ignore(() -> templateMapper.selectList(
            new LambdaQueryWrapper<FocusTemplate>().eq(FocusTemplate::getTenantId, master)));
        List<FocusSubject> subjects = TenantHelper.ignore(() -> subjectMapper.selectList(
            new LambdaQueryWrapper<FocusSubject>().eq(FocusSubject::getTenantId, master)));
        List<FocusTrainTool> tools = TenantHelper.ignore(() -> toolMapper.selectList(
            new LambdaQueryWrapper<FocusTrainTool>().eq(FocusTrainTool::getTenantId, master)));

        TenantHelper.dynamic(tenantId, () -> {
            Long dimCount = dimensionMapper.selectCount(new LambdaQueryWrapper<FocusDimension>().eq(FocusDimension::getTenantId, tenantId));
            if (dimCount == null || dimCount == 0) {
                for (FocusDimension e : dims) {
                    e.setId(null);
                    e.setTenantId(tenantId);
                    e.setCreateDept(null);
                    e.setCreateBy(null);
                    e.setCreateTime(null);
                    e.setUpdateBy(null);
                    e.setUpdateTime(null);
                    dimensionMapper.insert(e);
                }
                for (FocusAssessTask e : tasks) {
                    e.setId(null);
                    e.setTenantId(tenantId);
                    e.setCreateDept(null);
                    e.setCreateBy(null);
                    e.setCreateTime(null);
                    e.setUpdateBy(null);
                    e.setUpdateTime(null);
                    assessTaskMapper.insert(e);
                }
                for (FocusThresholdVersion e : thresholds) {
                    e.setId(null);
                    e.setTenantId(tenantId);
                    e.setCreateDept(null);
                    e.setCreateBy(null);
                    e.setCreateTime(null);
                    e.setUpdateBy(null);
                    e.setUpdateTime(null);
                    thresholdVersionMapper.insert(e);
                }
                for (FocusLevel e : levels) {
                    e.setId(null);
                    e.setTenantId(tenantId);
                    e.setCreateDept(null);
                    e.setCreateBy(null);
                    e.setCreateTime(null);
                    e.setUpdateBy(null);
                    e.setUpdateTime(null);
                    levelMapper.insert(e);
                }
                for (FocusGoalLibrary e : goals) {
                    e.setId(null);
                    e.setTenantId(tenantId);
                    e.setCreateDept(null);
                    e.setCreateBy(null);
                    e.setCreateTime(null);
                    e.setUpdateBy(null);
                    e.setUpdateTime(null);
                    goalLibraryMapper.insert(e);
                }
                for (FocusTemplate e : templates) {
                    e.setId(null);
                    e.setTenantId(tenantId);
                    e.setCreateDept(null);
                    e.setCreateBy(null);
                    e.setCreateTime(null);
                    e.setUpdateBy(null);
                    e.setUpdateTime(null);
                    templateMapper.insert(e);
                }
                for (FocusSubject e : subjects) {
                    e.setId(null);
                    e.setTenantId(tenantId);
                    e.setCreateDept(null);
                    e.setCreateBy(null);
                    e.setCreateTime(null);
                    e.setUpdateBy(null);
                    e.setUpdateTime(null);
                    subjectMapper.insert(e);
                }
                for (FocusTrainTool e : tools) {
                    e.setId(null);
                    e.setTenantId(tenantId);
                    e.setCreateDept(null);
                    e.setCreateBy(null);
                    e.setCreateTime(null);
                    e.setUpdateBy(null);
                    e.setUpdateTime(null);
                    toolMapper.insert(e);
                }
            }
        });
    }
}
