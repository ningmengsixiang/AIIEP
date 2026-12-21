package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusAssessmentBo;
import org.dromara.focus.domain.bo.FocusAssessmentInvalidateBo;
import org.dromara.focus.domain.bo.FocusAssessmentItemBo;
import org.dromara.focus.domain.bo.FocusAssessmentReviewBo;
import org.dromara.focus.domain.bo.FocusAssessmentStartBo;
import org.dromara.focus.domain.vo.FocusAssessmentCompareVo;
import org.dromara.focus.domain.vo.FocusAssessmentDetailVo;
import org.dromara.focus.domain.vo.FocusAssessmentExportVo;
import org.dromara.focus.domain.vo.FocusAssessmentItemVo;
import org.dromara.focus.domain.vo.FocusAssessmentReferenceVo;
import org.dromara.focus.domain.vo.FocusAssessmentReportVo;
import org.dromara.focus.domain.vo.FocusAssessmentVo;

import java.util.List;

/**
 * 评估服务接口（F3.1–F3.9，T11）
 *
 * @author aiep-focus
 */
public interface IFocusAssessmentService {

    /** 评估分页列表（按儿童数据范围过滤） */
    TableDataInfo<FocusAssessmentVo> queryPageList(FocusAssessmentBo bo, PageQuery pageQuery);

    /** 评估详情（9 维度任务配置、明细、得分、复核信息） */
    FocusAssessmentDetailVo queryDetail(Long id);

    /** 可引用评估列表（按儿童过滤且仅 status=3 已完成复核，R03 / AC-04，供计划引用） */
    List<FocusAssessmentReferenceVo> listReferenceable(Long childId);

    /** 发起评估（校验同意、儿童在训、同类型进行中 / 待复核唯一） */
    Long start(FocusAssessmentStartBo bo);

    /** 保存单条表现项（仅进行中可写；同 item_key 覆盖） */
    FocusAssessmentItemVo recordItem(Long id, FocusAssessmentItemBo bo);

    /** 删除表现项（仅进行中可删） */
    void deleteItem(Long itemId);

    /** 提交复核（校验各维度覆盖，生成维度得分与总分，1 → 2） */
    void submit(Long id);

    /** 复核（2 → 3 通过 / 2 → 1 退回；受 focus.review.self.allow 控制） */
    void review(Long id, FocusAssessmentReviewBo bo);

    /** 作废（未被计划 / 报告引用，status=4 且软删除，写审计） */
    void invalidate(Long id, FocusAssessmentInvalidateBo bo);

    /** 评估报告数据（仅已完成；儿童脱敏、维度得分 / 雷达、优势关注、观察记录、来源与合规声明，F3.7） */
    FocusAssessmentReportVo queryReport(Long id);

    /** 复评对比（两次已完成且同框架版本的同儿童评估；缺失维度显示未评估不补 0，F3.8） */
    FocusAssessmentCompareVo compare(Long baseId, Long targetId);

    /** 导出评估报告 PDF（水印 + OSS 15 分钟预签名链接 + export 审计，F3.7） */
    FocusAssessmentExportVo exportReport(Long id);
}
