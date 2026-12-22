package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusPlanBo;
import org.dromara.focus.domain.bo.FocusPlanCloseBo;
import org.dromara.focus.domain.bo.FocusPlanCreateBo;
import org.dromara.focus.domain.bo.FocusPlanGoalBo;
import org.dromara.focus.domain.bo.FocusPlanReviewBo;
import org.dromara.focus.domain.bo.FocusPlanReviseBo;
import org.dromara.focus.domain.bo.FocusPlanServiceBo;
import org.dromara.focus.domain.bo.FocusPlanSignBo;
import org.dromara.focus.domain.bo.FocusPlanUpdateBo;
import org.dromara.focus.domain.vo.FocusPlanBoardVo;
import org.dromara.focus.domain.vo.FocusPlanCompareVo;
import org.dromara.focus.domain.vo.FocusPlanDetailVo;
import org.dromara.focus.domain.vo.FocusPlanSignVo;
import org.dromara.focus.domain.vo.FocusPlanVersionVo;
import org.dromara.focus.domain.vo.FocusPlanVo;

import java.util.List;

/**
 * 个别化计划聚合服务接口（IEP / IRP / 送教上门教育康复方案，F4.1–F4.11）
 *
 * @author aiep-focus
 */
public interface IFocusPlanService {

    /** 计划分页列表（按儿童数据范围过滤，含当前版本标记） */
    TableDataInfo<FocusPlanVo> queryPageList(FocusPlanBo bo, PageQuery pageQuery);

    /** 计划详情（目标、服务、会议、签字、评量、版本链、评估依据） */
    FocusPlanDetailVo queryDetail(Long id);

    /** 新建草稿（仅可引用已完成评估；同童同类型不得已有生效 / 执行中 / 待复评计划） */
    Long createDraft(FocusPlanCreateBo bo);

    /** 更新草稿基础信息（仅草稿） */
    void updateDraft(FocusPlanUpdateBo bo);

    /** 新增目标（仅草稿） */
    Long addGoal(FocusPlanGoalBo bo);

    /** 修改目标（仅草稿） */
    void updateGoal(FocusPlanGoalBo bo);

    /** 删除目标（逻辑删除，仅草稿） */
    void deleteGoal(Long goalId);

    /** 新增支持服务（仅草稿） */
    Long addService(FocusPlanServiceBo bo);

    /** 修改支持服务（仅草稿） */
    void updateService(FocusPlanServiceBo bo);

    /** 删除支持服务（逻辑删除，仅草稿） */
    void deleteService(Long serviceId);

    /** 提交审议（0→1，校验长 / 短期目标齐全、短期目标六项量化字段与来源评估仍有效） */
    void submit(Long id);

    /** 审核（1→2 通过 / 1→0 退回并记录原因） */
    void review(Long id, FocusPlanReviewBo bo);

    /** 签字生效（2→3，监护人签字 + 机构签发双签齐全，发布 PlanEffective） */
    FocusPlanSignVo sign(Long id, FocusPlanSignBo bo);

    /** 发起修订（3/4/5 且当前版本 → 复制 vN+1 草稿，返回新草稿 id） */
    Long revise(Long id, FocusPlanReviseBo bo);

    /** 结案（4/5→6，写入结案总结，结案后只读） */
    void close(Long id, FocusPlanCloseBo bo);

    /** 版本链列表 */
    List<FocusPlanVersionVo> versions(Long id);

    /** 版本差异对比 */
    FocusPlanCompareVo compare(Long oldId, Long newId);

    /** 执行看板（目标状态、训练场次 / 时长、周计划完成率、超期提示） */
    FocusPlanBoardVo board(Long id);

    /**
     * 首个训练场次完成联动：当前版本计划 已生效(3) → 执行中(4)，写计划编辑审计。
     *
     * <p>内部领域联动方法，不做儿童范围校验（由事件触发方完成）；计划不在 3 或非当前版本时
     * 保持原状态不报错，返回是否实际发生状态迁移。</p>
     */
    boolean markExecuting(Long planId);
}