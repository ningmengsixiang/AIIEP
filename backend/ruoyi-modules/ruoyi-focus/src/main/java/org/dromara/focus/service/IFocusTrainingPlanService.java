package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusTrainingPlanBo;
import org.dromara.focus.domain.bo.FocusTrainingPlanResolveBo;
import org.dromara.focus.domain.vo.FocusTrainingPlanVo;

/**
 * 训练计划项服务（F5.1 / R08 / R09 / AC-08 / T17）
 *
 * @author aiep-focus
 */
public interface IFocusTrainingPlanService {

    /** 训练计划项分页列表（按儿童数据范围与筛选条件） */
    TableDataInfo<FocusTrainingPlanVo> queryPageList(Long childId, Long planId, String status,
                                                     String execStatus, String changeFlag, String keyword,
                                                     Long implementerId, PageQuery pageQuery);

    /** 新增训练计划项（绑定当前生效 / 执行中计划的短期目标或管理员标记的非目标活动） */
    Long addTrainingPlan(FocusTrainingPlanBo bo);

    /** 修改训练计划项（仅生效且无待确认目标变更） */
    void editTrainingPlan(FocusTrainingPlanBo bo);

    /** 停用训练计划项（1 生效 → 2 停用） */
    void disableTrainingPlan(Long id);

    /** 目标变更确认（keep 保留并改绑新版本对应目标 / replace 改绑指定新目标 / void 作废） */
    void resolveChange(Long id, FocusTrainingPlanResolveBo bo);

    /**
     * 计划修订版生效后，将旧版本关联短期目标且未完成的生效计划项标记 change_flag=1。
     *
     * @return 标记行数
     */
    int markChangedByPlan(Long oldPlanId, Integer oldVersion);
}