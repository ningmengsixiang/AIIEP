package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusLevelBo;
import org.dromara.focus.domain.bo.FocusLevelStatusBo;
import org.dromara.focus.domain.vo.FocusLevelVo;

import java.util.List;

/**
 * 关卡库配置服务（F12.3 / T17）
 *
 * @author aiep-focus
 */
public interface IFocusLevelService {

    /** 关卡库列表（关键字 / 难度 / 状态 / 形态筛选） */
    List<FocusLevelVo> queryLevelList(String keyword, String difficulty, String status, String gameType);

    /** 新增关卡（编码租户内唯一；状态默认上架） */
    Long addLevel(FocusLevelBo bo);

    /** 修改关卡（不提供删除，下架通过状态切换） */
    void editLevel(FocusLevelBo bo);

    /** 关卡上下架（1上架 0下架） */
    void changeStatus(Long id, FocusLevelStatusBo bo);
}