package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;

import java.util.Map;

/** 数字疗法处方与开方（T39 / F16.2）。 */
public interface IFocusDtxRxService {
    TableDataInfo<Map<String, Object>> page(Map<String, Object> query, PageQuery pageQuery);
    Map<String, Object> detail(Long id);
    Map<String, Object> create(Map<String, Object> body);
    Map<String, Object> update(Long id, Map<String, Object> body);
    Map<String, Object> start(Long id);
    Map<String, Object> stop(Long id, Map<String, Object> body);
    Map<String, Object> complete(Long id);
    Map<String, Object> createPairCode(Long id);
}
