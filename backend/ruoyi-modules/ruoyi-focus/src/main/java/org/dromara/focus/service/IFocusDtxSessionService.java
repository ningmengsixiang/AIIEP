package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;

import java.util.List;
import java.util.Map;

/** 数字疗法场次、儿童端配对与幂等回传（T39 / T40 / T41）。 */
public interface IFocusDtxSessionService {
    TableDataInfo<Map<String, Object>> page(Map<String, Object> query, PageQuery pageQuery);
    List<Map<String, Object>> exportRows(Map<String, Object> query);
    Map<String, Object> detail(Long id);
    Map<String, Object> pair(String pairCode);
    Map<String, Object> context(String token);
    Map<String, Object> start(String token, Map<String, Object> body);
    Map<String, Object> finish(String token, String sessionId, Map<String, Object> body);
    Map<String, Object> abort(String token, String sessionId, Map<String, Object> body);
    Map<String, Object> safety(String token, Map<String, Object> body);
}
