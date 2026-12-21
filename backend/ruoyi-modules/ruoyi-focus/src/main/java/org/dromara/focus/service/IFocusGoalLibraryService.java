package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusGoalLibraryBo;
import org.dromara.focus.domain.vo.FocusGoalLibraryVo;

import java.util.List;

/**
 * 目标库配置服务（F4.4 / F12.3 / T16）
 *
 * @author aiep-focus
 */
public interface IFocusGoalLibraryService {

    /** 目标库列表（按维度 / 年龄段 / 难度 / 状态 / 关键字筛选） */
    List<FocusGoalLibraryVo> queryGoalLibrary(String keyword, String dimensionCode, String ageRange,
                                              String difficulty, String status);

    /** 新增目标库条目 */
    Long addGoalLibrary(FocusGoalLibraryBo bo);

    /** 修改目标库条目 */
    void editGoalLibrary(FocusGoalLibraryBo bo);

    /** 逻辑删除目标库条目 */
    void removeGoalLibrary(Long id);
}