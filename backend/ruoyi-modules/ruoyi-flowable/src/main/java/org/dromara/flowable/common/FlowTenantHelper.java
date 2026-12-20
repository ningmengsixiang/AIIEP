package org.dromara.flowable.common;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;

/**
 * 流程多租户工具: Flowable 实体原生 tenantId 与登录租户的绑定/校验
 */
public class FlowTenantHelper {

    public static final String GROUP_SEPARATOR = ":";

    public static String tenant() {
        return LoginHelper.getTenantId();
    }

    public static String userId() {
        return String.valueOf(LoginHelper.getUserId());
    }

    /** 候选组 = 租户ID:角色标识, 避免跨租户同角色串任务 */
    public static String group(String roleKey) {
        return tenant() + GROUP_SEPARATOR + roleKey;
    }

    public static void assertTenant(String entityTenantId) {
        if (!StringUtils.equals(tenant(), entityTenantId)) {
            throw new ServiceException("无权操作其它租户的流程数据");
        }
    }

    /** 超级管理员或租户管理员 */
    public static boolean isAdmin() {
        return LoginHelper.isSuperAdmin() || LoginHelper.isTenantAdmin();
    }
}