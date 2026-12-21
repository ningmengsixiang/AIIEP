package org.dromara.focus.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 儿童档案详情视图对象（含负责关系成员、同意摘要、在训计划摘要）
 *
 * @author aiep-focus
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FocusChildDetailVo extends FocusChildVo {

    private static final long serialVersionUID = 1L;

    /** 个案团队成员 */
    private List<FocusChildMemberVo> members;

    /** 知情同意记录摘要（最近在前） */
    private List<FocusChildConsentBriefVo> consents;

    /** 计划及版本摘要（最近在前） */
    private List<FocusChildPlanBriefVo> plans;
}