package org.dromara.focus.domain.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.focus.constant.FocusErrorCode;
import org.dromara.focus.domain.FocusChild;
import org.dromara.focus.domain.FocusChildMember;
import org.dromara.focus.mapper.FocusChildMemberMapper;
import org.dromara.focus.service.AuditRecorder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * 儿童数据范围领域服务（DS02，R11 / AC-12 / AC-24 / AC-21）。
 *
 * <ul>
 *   <li>机构管理员（含平台超管）：本租户全部儿童；</li>
 *   <li>其他角色（教师 / 治疗师 / 医师）：仅 {@code focus_child_member} 中登记的负责儿童；</li>
 *   <li>无权访问 / 不存在（含跨租户）一律写 {@code action=scope_denied, result=0} 审计并拒绝。</li>
 * </ul>
 *
 * @author aiep-focus
 */
@Slf4j
@Component
public class ChildScopeService {

    private final FocusChildMemberMapper memberMapper;
    private final AuditRecorder auditRecorder;
    private final TransactionTemplate requiresNewTx;

    public ChildScopeService(FocusChildMemberMapper memberMapper,
                             AuditRecorder auditRecorder,
                             PlatformTransactionManager transactionManager) {
        this.memberMapper = memberMapper;
        this.auditRecorder = auditRecorder;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 是否管理员视角（平台超管 / 租户管理员角色 admin） */
    public boolean isAdmin() {
        try {
            return LoginHelper.isSuperAdmin() || LoginHelper.isTenantAdmin();
        } catch (Exception e) {
            return false;
        }
    }

    /** 是否该儿童的个案团队成员（focus_child_member 含主责与成员） */
    public boolean isMember(Long childId, Long userId) {
        if (childId == null || userId == null) {
            return false;
        }
        Long count = memberMapper.selectCount(Wrappers.<FocusChildMember>lambdaQuery()
            .eq(FocusChildMember::getChildId, childId)
            .eq(FocusChildMember::getUserId, userId));
        return count != null && count > 0;
    }

    /** 当前登录人是否可访问该儿童 */
    public boolean canAccess(Long childId) {
        if (isAdmin()) {
            return true;
        }
        return isMember(childId, LoginHelper.getUserId());
    }

    /**
     * 列表可见儿童 ID；{@code null} 表示管理员不限制，空列表表示无可见儿童。
     */
    public List<Long> listVisibleChildIds() {
        if (isAdmin()) {
            return null;
        }
        Long userId = LoginHelper.getUserId();
        List<FocusChildMember> rows = memberMapper.selectList(Wrappers.<FocusChildMember>lambdaQuery()
            .eq(FocusChildMember::getUserId, userId));
        List<Long> result = new ArrayList<>();
        if (rows != null) {
            for (FocusChildMember row : rows) {
                Long id = row.getChildId();
                if (id != null && !result.contains(id)) {
                    result.add(id);
                }
            }
        }
        return result;
    }

    /**
     * 校验当前登录人可访问该儿童；无权时写审计并抛 40303。
     */
    public void assertAccess(FocusChild child) {
        if (child == null) {
            throw new org.dromara.common.core.exception.ServiceException("数据不存在", 404);
        }
        if (canAccess(child.getId())) {
            return;
        }
        recordDenied(child.getId(), "40303 " + FocusErrorCode.CHILD_SCOPE_DENIED.getMessage());
        throw FocusErrorCode.CHILD_SCOPE_DENIED.exception();
    }

    /**
     * 记录越权 / 不存在访问尝试（独立事务，避免被外层业务事务回滚）。
     *
     * @param childId  尝试访问的儿童 ID
     * @param errorMsg 失败说明（不包含被访问儿童的真实姓名等敏感信息）
     */
    public void recordDenied(Long childId, String errorMsg) {
        String tenantId = currentTenantId();
        if (StrUtil.isBlank(tenantId)) {
            return;
        }
        try {
            requiresNewTx.executeWithoutResult(status -> auditRecorder.record(tenantId, "child", "scope_denied",
                "child", childId == null ? null : String.valueOf(childId), null, null, null, "0", errorMsg));
        } catch (Exception e) {
            log.warn("越权审计写入失败 childId={}", childId, e);
        }
    }

    private String currentTenantId() {
        try {
            return TenantHelper.getTenantId();
        } catch (Exception e) {
            return null;
        }
    }
}