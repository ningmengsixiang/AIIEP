package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusOrgProfileBo;
import org.dromara.focus.domain.vo.FocusOrgProfileVo;

/**
 * 机构资料服务
 *
 * @author aiep-focus
 */
public interface IFocusOrgProfileService {

    /**
     * 查询当前租户的机构资料（不存在返回 null）
     */
    FocusOrgProfileVo queryProfile();

    /**
     * 编辑当前租户的机构资料（不存在则新增）
     */
    void updateProfile(FocusOrgProfileBo bo);
}
