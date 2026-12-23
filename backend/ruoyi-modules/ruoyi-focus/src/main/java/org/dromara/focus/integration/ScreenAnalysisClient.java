package org.dromara.focus.integration;

import java.util.Map;

/** 筛查分析适配器 SPI（F14.4 / T36）：POST /screen/analyze、GET /screen/analyze/{taskId} */
public interface ScreenAnalysisClient {

    /** 提交分析任务，返回 taskId */
    String submit(String screenNo, Long screenId, Map<String, Object> quality);

    /** 查询分析结果：status=pending|success|failed */
    Map<String, Object> query(String taskId);
}
