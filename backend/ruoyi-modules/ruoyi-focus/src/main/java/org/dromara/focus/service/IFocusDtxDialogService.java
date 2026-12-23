package org.dromara.focus.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;

import java.util.Map;

/** T40 NPC 对话、安全守护与管理端 AI 对话抽检（20125）。 */
public interface IFocusDtxDialogService {

    Map<String, Object> dialog(String token, String sessionId, Map<String, Object> body);

    TableDataInfo<Map<String, Object>> reviewPage(Map<String, Object> query, PageQuery pageQuery);

    Map<String, Object> reviewDetail(Long id);

    Map<String, Object> markReview(Long id, Map<String, Object> body);
}
