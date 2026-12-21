package org.dromara.focus.service;

import org.dromara.focus.domain.bo.FocusTemplateBo;
import org.dromara.focus.domain.vo.FocusTemplateVo;

import java.util.List;

/**
 * 模板配置服务（F4.12 / F12.3 / T16）
 *
 * @author aiep-focus
 */
public interface IFocusTemplateService {

    /** 模板列表（按模板类型 / 状态 / 关键字筛选） */
    List<FocusTemplateVo> queryTemplateList(String keyword, String tplType, String status);

    /** 新增模板（同类型版本唯一；强制字段锁定） */
    Long addTemplate(FocusTemplateBo bo);

    /** 修改模板（类型与版本不可改；强制字段不可删除或修改；章节须保留全部强制字段） */
    void editTemplate(FocusTemplateBo bo);
}