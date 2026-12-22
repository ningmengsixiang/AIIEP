package org.dromara.focus.domain.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 角色工作台聚合结果（F1.7 / AC-15 / AC-25 / T09）
 *
 * <p>按当前登录角色权限与儿童数据范围实时聚合待办与到期提醒；
 * 前端按 {@code group} 分组渲染卡片，卡片最多返回 8 条明细 + 总数 + 「查看全部」筛选路径。</p>
 *
 * @author aiep-focus
 */
@Data
public class FocusWorkbenchSummaryVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前租户编号 */
    private String tenantId;

    /** 当前登录用户角色标识（sys_role.role_key） */
    private List<String> roles = new ArrayList<>();

    /** 是否机构管理员 / 平台超管视角 */
    private Boolean admin;

    /** 核心指标（在册儿童、执行中计划、待完成评估、本周训练、待办 / 提醒汇总） */
    private FocusWorkbenchKpiVo kpi = new FocusWorkbenchKpiVo();

    /** 待办与提醒卡片（含空数据卡片；到期提醒卡片 total=0 时由前端决定隐藏或展示空态） */
    private List<FocusWorkbenchCardVo> cards = new ArrayList<>();
}