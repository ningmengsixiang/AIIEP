package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;

import java.util.List;
import java.util.Map;

/** 数字疗法场景库与版本（T38 / F16.1 / F16.6）。 */
public interface IFocusDtxSceneService {
    TableDataInfo<Map<String, Object>> page(Map<String, Object> query, PageQuery pageQuery);
    Map<String, Object> detail(Long id);
    Map<String, Object> create(Map<String, Object> body);
    Map<String, Object> update(Long id, Map<String, Object> body);
    Map<String, Object> submit(Long id);
    Map<String, Object> approve(Long id, Map<String, Object> body);
    Map<String, Object> offline(Long id, Map<String, Object> body);
    Map<String, Object> newVersion(Long id);
    List<Map<String, Object>> publishedScenes(String tenantId);
}
