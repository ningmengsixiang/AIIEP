package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.focus.domain.bo.FocusFamilyObservationBo;
import org.dromara.focus.domain.bo.FocusFamilyObservationReviewBo;
import org.dromara.focus.domain.bo.FocusGuidanceContentBo;
import org.dromara.focus.domain.vo.FocusFamilyObservationVo;
import org.dromara.focus.domain.vo.FocusGuidanceContentVo;
import org.dromara.focus.domain.vo.FocusParentGuidanceVo;

import java.util.List;
import java.util.Map;

/**
 * 居家干预指导库与家庭观察服务（F17.3 / F17.5 / F17.9 / T33）。
 *
 * @author aiep-focus
 */
public interface IFocusFamilySupportService {

    // ==================== 管理端指导库 ====================

    TableDataInfo<FocusGuidanceContentVo> guidanceList(String dimension, Integer age, String scene,
                                                       String status, String keyword, PageQuery pageQuery);

    FocusGuidanceContentVo guidanceDetail(Long id);

    FocusGuidanceContentVo guidanceCreate(FocusGuidanceContentBo bo);

    FocusGuidanceContentVo guidanceUpdate(Long id, FocusGuidanceContentBo bo);

    FocusGuidanceContentVo guidanceSubmit(Long id);

    FocusGuidanceContentVo guidanceApprove(Long id);

    FocusGuidanceContentVo guidanceOffline(Long id, String reason);

    // ==================== 家长端指导库 ====================

    Map<String, Object> parentLibrary(Long guardianId, String dimension, Integer age, String scene,
                                      String keyword, PageQuery pageQuery);

    FocusParentGuidanceVo parentLibraryDetail(Long guardianId, Long id);

    // ==================== 家庭观察 ====================

    List<FocusFamilyObservationVo> parentObservations(Long guardianId, Long childId);

    FocusFamilyObservationVo parentSubmitObservation(Long guardianId, FocusFamilyObservationBo bo);

    TableDataInfo<FocusFamilyObservationVo> familyObsList(Long childId, String status, String scene,
                                                          String keyword, PageQuery pageQuery);

    FocusFamilyObservationVo familyObsDetail(Long id);

    FocusFamilyObservationVo familyObsReview(Long id, FocusFamilyObservationReviewBo bo);
}
